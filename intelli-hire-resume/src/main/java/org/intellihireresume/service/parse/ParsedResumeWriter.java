package org.aibles.intellihireresume.service.parse;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aibles.intellihireresume.dto.ai.ParsedResume;
import org.aibles.intellihireresume.entity.ResumeContact;
import org.aibles.intellihireresume.entity.ResumeEducation;
import org.aibles.intellihireresume.entity.ResumeExperience;
import org.aibles.intellihireresume.entity.ResumeSkill;
import org.aibles.intellihireresume.entity.Skill;
import org.aibles.intellihireresume.entity.enums.CodeLevel;
import org.aibles.intellihireresume.entity.enums.ExperienceType;
import org.aibles.intellihireresume.entity.enums.ProficiencyLevel;
import org.aibles.intellihireresume.entity.enums.SkillType;
import org.aibles.intellihireresume.repository.ResumeContactRepository;
import org.aibles.intellihireresume.repository.ResumeEducationRepository;
import org.aibles.intellihireresume.repository.ResumeExperienceRepository;
import org.aibles.intellihireresume.repository.ResumeSkillRepository;
import org.aibles.intellihireresume.service.SkillProfileService;
import org.aibles.intellihireresume.service.catalog.SkillCatalogService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Replaces a resume's contact, experiences, educations and skills with what the AI read,
 * then rebuilds the skill profile in the same transaction.
 * The AI answer is untrusted input: every value is checked against the column it goes into,
 * and an item that cannot be stored (no company, no school, no skill name) is dropped.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ParsedResumeWriter {

    static final int MAX_PRIMARY_SKILLS = 5;
    private static final BigDecimal MAX_YEARS = new BigDecimal("50");

    private final ResumeContactRepository contactRepository;
    private final ResumeExperienceRepository experienceRepository;
    private final ResumeEducationRepository educationRepository;
    private final ResumeSkillRepository resumeSkillRepository;
    private final SkillCatalogService skillCatalogService;
    private final SkillProfileService skillProfileService;

    @Transactional
    public void write(String resumeId, ParsedResume parsed) {
        writeContact(resumeId, parsed.contact());
        // Bulk deletes run at once; inserting first would hit UNIQUE(resume_id, skill_id).
        experienceRepository.deleteAllByResumeId(resumeId);
        educationRepository.deleteAllByResumeId(resumeId);
        resumeSkillRepository.deleteAllByResumeId(resumeId);
        int experiences = writeExperiences(resumeId, parsed.experiences());
        int educations = writeEducations(resumeId, parsed.educations());
        int skills = writeSkills(resumeId, parsed.skills());
        log.info("AI filled resume {}: {} experiences, {} educations, {} skills", resumeId, experiences, educations, skills);
        skillProfileService.rebuild(resumeId, parsed.summary(),
                parseEnum(CodeLevel.class, parsed.codeLevel()).orElse(null), cut(parsed.codeLevelReason(), 1000));
    }

    private void writeContact(String resumeId, ParsedResume.Contact c) {
        if (c == null) {
            return;
        }
        ResumeContact contact = contactRepository.findByResumeId(resumeId)
                .orElseGet(() -> ResumeContact.builder().resumeId(resumeId).build());
        contact.setFullName(cut(c.fullName(), 255));
        contact.setEmail(cut(c.email(), 255));
        contact.setPhone(cut(c.phone(), 30));
        contact.setLocation(cut(c.location(), 255));
        contact.setLinkedinUrl(cut(c.linkedinUrl(), 500));
        contactRepository.save(contact);
    }

    private int writeExperiences(String resumeId, List<ParsedResume.Experience> items) {
        int count = 0;
        for (ParsedResume.Experience e : nullSafe(items)) {
            String company = cut(e.company(), 255);
            String title = cut(e.title(), 255);
            if (company == null || title == null) {
                continue;
            }
            boolean current = Boolean.TRUE.equals(e.current());
            LocalDate start = toDate(e.startDate());
            LocalDate end = current ? null : toDate(e.endDate());
            if (start != null && end != null && end.isBefore(start)) {
                end = null;
            }
            experienceRepository.save(ResumeExperience.builder()
                    .resumeId(resumeId).company(company).title(title)
                    .startDate(start).endDate(end).current(current)
                    .type(parseEnum(ExperienceType.class, e.type()).orElse(ExperienceType.WORK))
                    .build());
            count++;
        }
        return count;
    }

    private int writeEducations(String resumeId, List<ParsedResume.Education> items) {
        int count = 0;
        for (ParsedResume.Education e : nullSafe(items)) {
            String school = cut(e.school(), 255);
            if (school == null) {
                continue;
            }
            Integer start = validYear(e.startYear());
            Integer end = validYear(e.endYear());
            if (start != null && end != null && end < start) {
                end = null;
            }
            educationRepository.save(ResumeEducation.builder()
                    .resumeId(resumeId).school(school)
                    .degree(cut(e.degree(), 255)).field(cut(e.field(), 255))
                    .startYear(start).endYear(end)
                    .build());
            count++;
        }
        return count;
    }

    private int writeSkills(String resumeId, List<ParsedResume.Skill> items) {
        Set<String> seenSkillIds = new HashSet<>();
        int primaries = 0;
        for (ParsedResume.Skill s : nullSafe(items)) {
            String name = cut(s.name(), 100);
            if (name == null) {
                continue;
            }
            Skill skill = skillCatalogService.findOrCreate(name, parseEnum(SkillType.class, s.type()).orElse(null));
            if (!skill.isActive() || !seenSkillIds.add(skill.getId())) {
                continue; // retired skill, or the AI listed the same skill twice ("Java" and "java")
            }
            boolean primary = Boolean.TRUE.equals(s.primary()) && primaries < MAX_PRIMARY_SKILLS;
            if (primary) {
                primaries++;
            }
            resumeSkillRepository.save(ResumeSkill.builder()
                    .resumeId(resumeId).skill(skill)
                    .proficiencyLevel(parseEnum(ProficiencyLevel.class, s.proficiencyLevel()).orElse(null))
                    .yearsExperience(clamp(s.yearsExperience(), BigDecimal.ZERO, MAX_YEARS, 1))
                    .confidenceScore(clamp(s.confidence(), BigDecimal.ZERO, BigDecimal.ONE, 2))
                    .evidenceText(cut(s.evidence(), 500))
                    .primary(primary)
                    .build());
        }
        return seenSkillIds.size();
    }

    /** "2022-03" -> 2022-03-01, "2022" -> 2022-01-01, anything else -> null. */
    static LocalDate toDate(String value) {
        if (value == null) {
            return null;
        }
        String v = value.trim();
        try {
            if (v.matches("\\d{4}-\\d{1,2}")) {
                String[] parts = v.split("-");
                return validYear(Integer.parseInt(parts[0])) == null ? null
                        : LocalDate.of(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), 1);
            }
            if (v.matches("\\d{4}")) {
                return validYear(Integer.parseInt(v)) == null ? null : LocalDate.of(Integer.parseInt(v), 1, 1);
            }
        } catch (RuntimeException invalidMonth) {
            return null;
        }
        return null;
    }

    /** Same range the education API accepts. */
    static Integer validYear(Integer year) {
        return year != null && year >= 1950 && year <= 2100 ? year : null;
    }

    static String cut(String value, int max) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String v = value.trim();
        return v.length() <= max ? v : v.substring(0, max);
    }

    static BigDecimal clamp(BigDecimal value, BigDecimal min, BigDecimal max, int scale) {
        if (value == null) {
            return null;
        }
        return value.max(min).min(max).setScale(scale, RoundingMode.HALF_UP);
    }

    static <E extends Enum<E>> Optional<E> parseEnum(Class<E> type, String value) {
        if (value == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(Enum.valueOf(type, value.trim().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException unknown) {
            return Optional.empty();
        }
    }

    private static <T> List<T> nullSafe(List<T> items) {
        return items == null ? List.of() : items.stream().filter(java.util.Objects::nonNull).toList();
    }
}
