package org.aibles.intellihireresume.service.profile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.aibles.intellihireresume.entity.ResumeExperience;
import org.aibles.intellihireresume.entity.ResumeSkill;
import org.aibles.intellihireresume.entity.ResumeSkillProfile.Signals;
import org.aibles.intellihireresume.entity.ResumeSkillProfile.TopSkill;
import org.aibles.intellihireresume.entity.Skill;
import org.aibles.intellihireresume.entity.enums.ExperienceType;
import org.aibles.intellihireresume.entity.enums.SeniorityLevel;
import org.aibles.intellihireresume.entity.enums.SkillType;

/** Pure calculations for the skill profile (no DB, no AI), so they are easy to test. */
public final class SkillProfileCalculator {

    static final int MAX_TOP_SKILLS = 10;
    private static final BigDecimal DEFAULT_CONFIDENCE = new BigDecimal("0.5");
    private static final BigDecimal PRIMARY_BOOST = new BigDecimal("1.5");
    private static final String NO_CATEGORY = "Other";

    private SkillProfileCalculator() {
    }

    /**
     * Total working time in years, from jobs and internships only (a personal project is not work experience).
     * Overlapping jobs count once; the end month counts
     * ("06/2024 - 07/2024" = 2 months); a current job runs to today; a job with only a start counts 1 month.
     */
    public static BigDecimal yearsEstimated(List<ResumeExperience> experiences, LocalDate today) {
        long months = months(experiences.stream().filter(e -> e.getType().isWork()).toList(), today);
        return BigDecimal.valueOf(months).divide(BigDecimal.valueOf(12), 1, RoundingMode.HALF_UP);
    }

    /**
     * Months on personal projects, counted like work time. Shown only: ten projects of the same kind add time,
     * not level (the level of the code itself is the AI's codeLevel).
     */
    public static int practiceMonths(List<ResumeExperience> experiences, LocalDate today) {
        return (int) months(experiences.stream()
                .filter(e -> e.getType() == ExperienceType.PERSONAL_PROJECT).toList(), today);
    }

    /** INTERN until the CV has a real job (WORK); then by years of work experience. */
    public static SeniorityLevel seniority(List<ResumeExperience> experiences, BigDecimal years) {
        boolean hadJob = experiences.stream().anyMatch(e -> e.getType() == ExperienceType.WORK);
        return hadJob ? SeniorityLevel.fromYears(years) : SeniorityLevel.INTERN;
    }

    private static long months(List<ResumeExperience> experiences, LocalDate today) {
        List<LocalDate[]> ranges = new ArrayList<>();
        for (ResumeExperience e : experiences) {
            if (e.getStartDate() == null || e.getStartDate().isAfter(today)) {
                continue;
            }
            LocalDate end = e.isCurrent() ? today
                    : (e.getEndDate() != null ? e.getEndDate() : e.getStartDate()).plusMonths(1);
            if (end.isAfter(today)) {
                end = today;
            }
            ranges.add(new LocalDate[] {e.getStartDate(), end});
        }
        ranges.sort(Comparator.comparing(r -> r[0]));

        long months = 0;
        LocalDate[] current = null;
        for (LocalDate[] r : ranges) {
            if (current == null || r[0].isAfter(current[1])) {
                months += current == null ? 0 : ChronoUnit.MONTHS.between(current[0], current[1]);
                current = r;
            } else if (r[1].isAfter(current[1])) {
                current[1] = r[1];
            }
        }
        months += current == null ? 0 : ChronoUnit.MONTHS.between(current[0], current[1]);
        return months;
    }

    public static List<TopSkill> topSkills(List<ResumeSkill> skills) {
        return skills.stream()
                .map(rs -> new TopSkill(rs.getSkill().getId(), rs.getSkill().getName(),
                        rs.getSkill().getType().name(), rs.getSkill().getCategory(), score(rs)))
                .sorted(Comparator.comparing(TopSkill::score).reversed().thenComparing(TopSkill::name))
                .limit(MAX_TOP_SKILLS)
                .toList();
    }

    static BigDecimal score(ResumeSkill rs) {
        BigDecimal confidence = rs.getConfidenceScore() != null ? rs.getConfidenceScore() : DEFAULT_CONFIDENCE;
        BigDecimal score = BigDecimal.valueOf(rs.getSkill().getType().getWeight()).multiply(confidence);
        if (rs.isPrimary()) {
            score = score.multiply(PRIMARY_BOOST);
        }
        return score.setScale(2, RoundingMode.HALF_UP);
    }

    public static Signals signals(List<ResumeExperience> experiences, int educationCount, List<ResumeSkill> skills) {
        Map<String, Integer> categories = new TreeMap<>();
        for (ResumeSkill rs : skills) {
            Skill skill = rs.getSkill();
            String category = skill.getCategory() != null ? skill.getCategory() : NO_CATEGORY;
            categories.merge(category, 1, Integer::sum);
        }
        int primary = (int) skills.stream().filter(ResumeSkill::isPrimary).count();
        int technical = (int) skills.stream().filter(rs -> rs.getSkill().getType() == SkillType.TECHNICAL).count();
        List<ResumeExperience> work = experiences.stream().filter(e -> e.getType().isWork()).toList();
        boolean working = work.stream().anyMatch(ResumeExperience::isCurrent);
        return new Signals(work.size(), experiences.size() - work.size(), educationCount, skills.size(), technical,
                primary, working, categories);
    }
}
