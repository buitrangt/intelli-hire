package org.aibles.intellihireresume.service.profile;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.aibles.intellihireresume.entity.ResumeExperience;
import org.aibles.intellihireresume.entity.ResumeSkill;
import org.aibles.intellihireresume.entity.ResumeSkillProfile.Signals;
import org.aibles.intellihireresume.entity.ResumeSkillProfile.TopSkill;
import org.aibles.intellihireresume.entity.Skill;
import org.aibles.intellihireresume.entity.enums.ExperienceType;
import org.aibles.intellihireresume.entity.enums.SeniorityLevel;
import org.aibles.intellihireresume.entity.enums.SkillType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SkillProfileCalculatorTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 15);

    private static ResumeExperience job(String start, String end, boolean current) {
        return ResumeExperience.builder()
                .startDate(start == null ? null : LocalDate.parse(start))
                .endDate(end == null ? null : LocalDate.parse(end))
                .current(current).build();
    }

    private static ResumeExperience project(String start, String end) {
        ResumeExperience e = job(start, end, end == null);
        e.setType(ExperienceType.PERSONAL_PROJECT);
        return e;
    }

    private static ResumeExperience internship(String start, String end) {
        ResumeExperience e = job(start, end, false);
        e.setType(ExperienceType.INTERNSHIP);
        return e;
    }

    private static ResumeSkill skill(String name, SkillType type, String category, String confidence, boolean primary) {
        Skill s = Skill.builder().name(name).type(type).category(category).build();
        s.setId("id-" + name);
        return ResumeSkill.builder().skill(s)
                .confidenceScore(confidence == null ? null : new BigDecimal(confidence))
                .primary(primary).build();
    }

    @Test
    void years_endMonthCounts_overlapCountsOnce() {
        List<ResumeExperience> jobs = List.of(
                job("2024-06-01", "2024-07-01", false),   // Jun + Jul = 2 months
                job("2022-01-01", "2022-12-01", false),   // 12 months
                job("2022-06-01", "2023-05-01", false));  // overlaps: extends to May 2023 -> 17 months in total
        assertThat(SkillProfileCalculator.yearsEstimated(jobs, TODAY)).isEqualByComparingTo("1.6"); // 19 / 12
    }

    @Test
    void years_currentJobRunsToToday_futureAndUndatedIgnored() {
        List<ResumeExperience> jobs = List.of(
                job("2023-11-15", null, true),             // 3 years to today
                job("2027-01-01", "2027-06-01", false),    // future: ignored
                job(null, "2020-01-01", false));           // no start: ignored
        assertThat(SkillProfileCalculator.yearsEstimated(jobs, TODAY)).isEqualByComparingTo("3.0");
    }

    @Test
    void years_personalProjectsDoNotCount_internshipsDo() {
        List<ResumeExperience> jobs = List.of(
                project("2024-06-01", "2024-07-01"),          // personal project: not work experience
                project("2025-06-01", null),
                internship("2026-01-01", "2026-03-01"));      // Jan + Feb + Mar = 3 months
        assertThat(SkillProfileCalculator.yearsEstimated(jobs, TODAY)).isEqualByComparingTo("0.3"); // 3 / 12
        assertThat(SkillProfileCalculator.yearsEstimated(jobs.subList(0, 2), TODAY)).isEqualByComparingTo("0");
    }

    @Test
    void seniority_internUntilFirstJob_evenWithManyProjectsAndInternships() {
        List<ResumeExperience> student = List.of(project("2020-01-01", "2025-12-01"), internship("2026-01-01", "2026-03-01"));
        assertThat(SkillProfileCalculator.seniority(student, new BigDecimal("0.3"))).isEqualTo(SeniorityLevel.INTERN);

        List<ResumeExperience> hired = List.of(job("2023-11-15", null, true));
        assertThat(SkillProfileCalculator.seniority(hired, new BigDecimal("0.4"))).isEqualTo(SeniorityLevel.JUNIOR);
        assertThat(SkillProfileCalculator.seniority(hired, new BigDecimal("3.0"))).isEqualTo(SeniorityLevel.MID);
    }

    @Test
    void practiceMonths_onlyPersonalProjects_overlapsOnce() {
        List<ResumeExperience> all = List.of(
                project("2024-06-01", "2024-07-01"),          // 2 months
                project("2024-07-01", "2024-08-01"),          // overlaps July: +1 month
                internship("2026-01-01", "2026-03-01"),       // not practice
                job("2022-01-01", "2022-12-01", false));      // not practice
        assertThat(SkillProfileCalculator.practiceMonths(all, TODAY)).isEqualTo(3);
    }

    @Test
    void years_noExperience_isZero() {
        assertThat(SkillProfileCalculator.yearsEstimated(List.of(), TODAY)).isEqualByComparingTo("0");
    }

    @ParameterizedTest
    @CsvSource({"0,JUNIOR", "1.9,JUNIOR", "2,MID", "4.9,MID", "5,SENIOR", "8,LEAD", "12,PRINCIPAL", "30,PRINCIPAL"})
    void seniority_fromYears(String years, SeniorityLevel expected) {
        assertThat(SeniorityLevel.fromYears(new BigDecimal(years))).isEqualTo(expected);
    }

    @Test
    void topSkills_rankedByWeightConfidenceAndPrimary() {
        List<TopSkill> top = SkillProfileCalculator.topSkills(List.of(
                skill("Teamwork", SkillType.SOFT, "Soft", "0.9", false),   // 1 x 0.9       = 0.90
                skill("Git", SkillType.TOOL, "DevOps", null, false),       // 2 x 0.5       = 1.00
                skill("C#", SkillType.TECHNICAL, "Game", "0.8", false),    // 3 x 0.8       = 2.40
                skill("Unity", SkillType.TECHNICAL, "Game", "0.9", true))); // 3 x 0.9 x 1.5 = 4.05

        assertThat(top).extracting(TopSkill::name).containsExactly("Unity", "C#", "Git", "Teamwork");
        assertThat(top.get(0).score()).isEqualByComparingTo("4.05");
        assertThat(top.get(0).category()).isEqualTo("Game");
    }

    @Test
    void topSkills_keepsOnlyTen() {
        List<ResumeSkill> many = new ArrayList<>();
        for (int i = 0; i < 15; i++) {
            many.add(skill("S" + i, SkillType.TECHNICAL, null, "0.5", false));
        }
        assertThat(SkillProfileCalculator.topSkills(many)).hasSize(SkillProfileCalculator.MAX_TOP_SKILLS);
    }

    @Test
    void signals_countCategoriesAndCurrentJob() {
        Signals signals = SkillProfileCalculator.signals(
                List.of(job("2024-01-01", null, true), job("2022-01-01", "2023-01-01", false),
                        project("2025-01-01", null)), 1,
                List.of(skill("Unity", SkillType.TECHNICAL, "Game", "0.9", true),
                        skill("C#", SkillType.TECHNICAL, "Game", "0.9", false),
                        skill("Rider", SkillType.TOOL, null, "0.5", false)));

        assertThat(signals.experienceCount()).isEqualTo(2);
        assertThat(signals.projectCount()).isEqualTo(1);
        assertThat(signals.technicalSkillCount()).isEqualTo(2);
        assertThat(signals.educationCount()).isEqualTo(1);
        assertThat(signals.skillCount()).isEqualTo(3);
        assertThat(signals.primarySkillCount()).isEqualTo(1);
        assertThat(signals.currentlyWorking()).isTrue();
        assertThat(signals.categories()).containsEntry("Game", 2).containsEntry("Other", 1);
    }

    @Test
    void signals_ongoingProjectIsNotAJob() {
        Signals signals = SkillProfileCalculator.signals(List.of(project("2025-01-01", null)), 0, List.of());

        assertThat(signals.currentlyWorking()).isFalse();
        assertThat(signals.experienceCount()).isZero();
        assertThat(signals.projectCount()).isEqualTo(1);
    }
}
