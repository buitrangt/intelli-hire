package org.aibles.intellihireresume.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.aibles.intellihireresume.entity.enums.JdAnalysisStatus;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** One AI comparison of a CV against a JD (plan section 4, jd_analyses). */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@Entity
@Table(name = "jd_analyses")
public class JdAnalysis extends BaseEntity {

    @Column(name = "user_id", nullable = false, length = 64, updatable = false)
    private String userId;

    @Column(name = "job_description_id", nullable = false, length = 36, updatable = false)
    private String jobDescriptionId;

    @Column(name = "resume_id", nullable = false, length = 36, updatable = false)
    private String resumeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private JdAnalysisStatus status = JdAnalysisStatus.QUEUED;

    /** 0-100, one decimal; null until COMPLETED. */
    @Column(name = "match_score", precision = 4, scale = 1)
    private BigDecimal matchScore;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "matched_skills", nullable = false, columnDefinition = "jsonb")
    @Builder.Default
    private List<MatchedSkill> matchedSkills = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "missing_skills", nullable = false, columnDefinition = "jsonb")
    @Builder.Default
    private List<MissingSkill> missingSkills = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "weak_skills", nullable = false, columnDefinition = "jsonb")
    @Builder.Default
    private List<WeakSkill> weakSkills = new ArrayList<>();

    /** At most 8 items, priority 1 (most urgent) first. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "practice_plan", nullable = false, columnDefinition = "jsonb")
    @Builder.Default
    private List<PracticeItem> practicePlan = new ArrayList<>();

    @Column(name = "summary", columnDefinition = "TEXT")
    private String summary;

    @Column(name = "ai_model", length = 100)
    private String aiModel;

    @Column(name = "error_message", length = 1000)
    private String errorMessage;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    /** A JD skill the CV shows, with the CV quote that shows it. */
    public record MatchedSkill(String skill, String evidence) {
    }

    /** required = a must-have of the JD (false = nice to have). */
    public record MissingSkill(String skill, boolean required) {
    }

    /** In the CV but with little evidence for what the JD asks. */
    public record WeakSkill(String skill, String reason) {
    }

    /**
     * What to practise. priority 1..5 (1 = first); questionTypes from technical / behavioral / coding;
     * difficulty EASY | MEDIUM | HARD.
     */
    public record PracticeItem(String skill, String topic, int priority, String reason, List<String> questionTypes,
                               String difficulty) {
    }
}
