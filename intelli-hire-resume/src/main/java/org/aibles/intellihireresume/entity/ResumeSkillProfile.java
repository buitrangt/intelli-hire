package org.aibles.intellihireresume.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.aibles.intellihireresume.entity.enums.CodeLevel;
import org.aibles.intellihireresume.entity.enums.SeniorityLevel;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** One per resume: what question service needs to pick interview topics and difficulty. */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@Entity
@Table(name = "resume_skill_profiles")
public class ResumeSkillProfile extends BaseEntity {

    @Column(name = "resume_id", nullable = false, length = 36, updatable = false)
    private String resumeId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "top_skills", nullable = false, columnDefinition = "jsonb")
    private List<TopSkill> topSkills;

    @Column(name = "years_estimated", nullable = false, precision = 4, scale = 1)
    private BigDecimal yearsEstimated;

    @Enumerated(EnumType.STRING)
    @Column(name = "seniority", nullable = false, length = 20)
    private SeniorityLevel seniority;

    @Column(name = "summary", columnDefinition = "TEXT")
    private String summary;

    /** Months on personal projects (overlaps once); shown to the user, not used for the level. */
    @Column(name = "practice_months", nullable = false)
    private int practiceMonths;

    /** Null when the CV links no readable GitHub code. */
    @Enumerated(EnumType.STRING)
    @Column(name = "code_level", length = 20)
    private CodeLevel codeLevel;

    @Column(name = "code_level_reason", columnDefinition = "TEXT")
    private String codeLevelReason;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "signals", nullable = false, columnDefinition = "jsonb")
    private Signals signals;

    /** A ranked skill; score = type weight x confidence x 1.5 when primary. */
    public record TopSkill(String skillId, String name, String type, String category, BigDecimal score) {
    }

    /** Counts the profile was computed from; categories = number of skills per catalogue category. */
    /**
     * experienceCount = jobs and internships; projectCount = personal/school projects, which give breadth
     * (and question topics) but no years of experience.
     */
    public record Signals(int experienceCount, int projectCount, int educationCount, int skillCount,
                          int technicalSkillCount, int primarySkillCount, boolean currentlyWorking,
                          Map<String, Integer> categories) {
    }
}
