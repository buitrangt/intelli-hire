package org.aibles.intellihireresume.service.parse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ParsedResumeWriterTest {

    private static final String RESUME = "r1";

    @Mock ResumeContactRepository contactRepository;
    @Mock ResumeExperienceRepository experienceRepository;
    @Mock ResumeEducationRepository educationRepository;
    @Mock ResumeSkillRepository resumeSkillRepository;
    @Mock SkillCatalogService skillCatalogService;
    @Mock SkillProfileService skillProfileService;
    @InjectMocks ParsedResumeWriter writer;

    private static Skill skill(String id, String name, boolean active) {
        Skill s = Skill.builder().name(name).type(SkillType.TECHNICAL).active(active).build();
        s.setId(id);
        return s;
    }

    private static ParsedResume.Skill aiSkill(String name, boolean primary) {
        return new ParsedResume.Skill(name, "technical", "advanced", new BigDecimal("2.5"),
                new BigDecimal("0.876"), "Built APIs with " + name, primary);
    }

    @Test
    void deletesOldSectionsBeforeInsertingNewOnes() {
        ParsedResume parsed = new ParsedResume(null,
                List.of(new ParsedResume.Experience("FPT", "Dev", "2022", null, false, "WORK")), null, null, "Java dev", null, null);

        writer.write(RESUME, parsed);

        InOrder order = inOrder(experienceRepository, educationRepository, resumeSkillRepository, skillProfileService);
        order.verify(experienceRepository).deleteAllByResumeId(RESUME);
        order.verify(educationRepository).deleteAllByResumeId(RESUME);
        order.verify(resumeSkillRepository).deleteAllByResumeId(RESUME);
        order.verify(experienceRepository).save(any());
        order.verify(skillProfileService).rebuild(RESUME, "Java dev", null, null);
        verifyNoInteractions(contactRepository);
    }

    @Test
    void codeLevel_parsedCaseInsensitive_unknownDropped() {
        writer.write(RESUME, new ParsedResume(null, null, null, null, "s", "intermediate", " Clear managers "));
        writer.write(RESUME, new ParsedResume(null, null, null, null, "s", "GURU", "x"));

        verify(skillProfileService).rebuild(RESUME, "s", CodeLevel.INTERMEDIATE, "Clear managers");
        verify(skillProfileService).rebuild(RESUME, "s", null, "x");
    }

    @Test
    void contact_updatesExistingRowAndTruncatesPhone() {
        ResumeContact existing = ResumeContact.builder().resumeId(RESUME).fullName("Old").build();
        when(contactRepository.findByResumeId(RESUME)).thenReturn(Optional.of(existing));

        writer.write(RESUME, new ParsedResume(
                new ParsedResume.Contact(" Nguyen Van A ", "a@x.com", "0".repeat(40), null, "  "), null, null, null, null, null, null));

        verify(contactRepository).save(existing);
        assertThat(existing.getFullName()).isEqualTo("Nguyen Van A");
        assertThat(existing.getPhone()).hasSize(30);
        assertThat(existing.getLinkedinUrl()).isNull();
    }

    @Test
    void experiences_skipIncompleteAndFixDates() {
        writer.write(RESUME, new ParsedResume(null, List.of(
                new ParsedResume.Experience("FPT", "Dev", "2022-03", "2024-13", false, "internship"),
                new ParsedResume.Experience("Viettel", "Lead", "2024-05", "2023", false, "PERSONAL_PROJECT"),
                new ParsedResume.Experience("Now Co", "Senior", "2024", "2025-01", true, "boss"),
                new ParsedResume.Experience(null, "No company", "2020", null, false, null)), null, null, null, null, null));

        ArgumentCaptor<ResumeExperience> saved = ArgumentCaptor.forClass(ResumeExperience.class);
        verify(experienceRepository, times(3)).save(saved.capture());
        List<ResumeExperience> rows = saved.getAllValues();
        assertThat(rows.get(0).getStartDate()).isEqualTo(LocalDate.of(2022, 3, 1));
        assertThat(rows.get(0).getEndDate()).as("month 13 is invalid").isNull();
        assertThat(rows.get(1).getEndDate()).as("end before start is dropped").isNull();
        assertThat(rows.get(2).isCurrent()).isTrue();
        assertThat(rows.get(2).getEndDate()).as("current job has no end").isNull();
        assertThat(rows).extracting(ResumeExperience::getType).as("case-insensitive; unknown -> WORK")
                .containsExactly(ExperienceType.INTERNSHIP, ExperienceType.PERSONAL_PROJECT, ExperienceType.WORK);
    }

    @Test
    void educations_skipWithoutSchoolAndOutOfRangeYears() {
        writer.write(RESUME, new ParsedResume(null, null, List.of(
                new ParsedResume.Education("PTIT", "Engineer", "IT", 2019, 2023),
                new ParsedResume.Education("Old School", null, null, 1800, 3000),
                new ParsedResume.Education(" ", "x", "y", 2019, 2023)), null, null, null, null));

        ArgumentCaptor<ResumeEducation> saved = ArgumentCaptor.forClass(ResumeEducation.class);
        verify(educationRepository, times(2)).save(saved.capture());
        assertThat(saved.getAllValues().get(0).getEndYear()).isEqualTo(2023);
        assertThat(saved.getAllValues().get(1).getStartYear()).isNull();
        assertThat(saved.getAllValues().get(1).getEndYear()).isNull();
    }

    @Test
    void skills_dedupeSkipInactiveClampAndMapEnums() {
        Skill java = skill("s-java", "Java", true);
        when(skillCatalogService.findOrCreate("Java", SkillType.TECHNICAL)).thenReturn(java);
        when(skillCatalogService.findOrCreate("java", SkillType.TECHNICAL)).thenReturn(java);
        when(skillCatalogService.findOrCreate("Flash", SkillType.TECHNICAL)).thenReturn(skill("s-flash", "Flash", false));

        writer.write(RESUME, new ParsedResume(null, null, null, List.of(
                aiSkill("Java", true), aiSkill("java", true), aiSkill("Flash", false),
                new ParsedResume.Skill(null, null, null, null, null, null, true)), null, null, null));

        ArgumentCaptor<ResumeSkill> saved = ArgumentCaptor.forClass(ResumeSkill.class);
        verify(resumeSkillRepository, times(1)).save(saved.capture());
        ResumeSkill row = saved.getValue();
        assertThat(row.getSkill()).isSameAs(java);
        assertThat(row.getProficiencyLevel()).isEqualTo(ProficiencyLevel.ADVANCED);
        assertThat(row.getConfidenceScore()).isEqualByComparingTo("0.88");
        assertThat(row.isPrimary()).isTrue();
    }

    @Test
    void skills_atMostFivePrimary_badValuesClampedOrDropped() {
        List<ParsedResume.Skill> skills = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            when(skillCatalogService.findOrCreate(eq("S" + i), any())).thenReturn(skill("id" + i, "S" + i, true));
            skills.add(new ParsedResume.Skill("S" + i, "weird", "guru", new BigDecimal("99"), new BigDecimal("-1"), null, true));
        }

        writer.write(RESUME, new ParsedResume(null, null, null, skills, null, null, null));

        ArgumentCaptor<ResumeSkill> saved = ArgumentCaptor.forClass(ResumeSkill.class);
        verify(resumeSkillRepository, times(7)).save(saved.capture());
        assertThat(saved.getAllValues()).filteredOn(ResumeSkill::isPrimary).hasSize(ParsedResumeWriter.MAX_PRIMARY_SKILLS);
        ResumeSkill first = saved.getAllValues().get(0);
        assertThat(first.getProficiencyLevel()).as("unknown level dropped").isNull();
        assertThat(first.getYearsExperience()).isEqualByComparingTo("50");
        assertThat(first.getConfidenceScore()).isEqualByComparingTo("0");
        verify(skillCatalogService).findOrCreate("S0", null);
    }
}
