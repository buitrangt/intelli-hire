package org.intellihireresume.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.intellihireresume.entity.enums.ClaimVerdict;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** One AI review per resume (upserted by POST /review/generate). */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@Entity
@Table(name = "resume_reviews")
public class ResumeReview extends BaseEntity {

    @Column(name = "resume_id", nullable = false, length = 36, updatable = false)
    private String resumeId;

    @Column(name = "overall_score", nullable = false, precision = 3, scale = 1)
    private BigDecimal overallScore;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "sections", nullable = false, columnDefinition = "jsonb")
    private Sections sections;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "strengths", nullable = false, columnDefinition = "jsonb")
    private List<String> strengths;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "weaknesses", nullable = false, columnDefinition = "jsonb")
    private List<String> weaknesses;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "priority_actions", nullable = false, columnDefinition = "jsonb")
    private List<String> priorityActions;

    /** CV project claims checked against the linked GitHub code; empty when the CV links none. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "claim_checks", nullable = false, columnDefinition = "jsonb")
    private List<ClaimCheck> claimChecks;

    /** score 0-10. */
    public record SectionScore(BigDecimal score, String feedback) {
    }

    /** Ignores unknown keys: reviews saved before "contact" was dropped still hold it. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Sections(SectionScore experience, SectionScore education,
                           SectionScore skills, SectionScore presentation) {
    }

    /** One CV claim (e.g. "Built an FSM for enemies") and what the repo's code shows. */
    public record ClaimCheck(String claim, String repo, ClaimVerdict verdict, String evidence) {
    }
}
