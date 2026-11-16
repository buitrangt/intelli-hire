package org.aibles.intellihireresume.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.aibles.intellihireresume.entity.enums.FileType;
import org.aibles.intellihireresume.entity.enums.JdSourceType;
import org.aibles.intellihireresume.entity.enums.JdStatus;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** A job description the user wants to practise for; owned by user_id like a resume. */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@Entity
@Table(name = "job_descriptions")
public class JobDescription extends BaseEntity {

    @Column(name = "user_id", nullable = false, length = 64, updatable = false)
    private String userId;

    @Column(name = "title", nullable = false, length = 255)
    private String title;

    @Column(name = "company_name", length = 255)
    private String companyName;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_type", nullable = false, length = 10, updatable = false)
    private JdSourceType sourceType;

    @Column(name = "raw_text", nullable = false, columnDefinition = "TEXT")
    private String rawText;

    /** True when an uploaded file had more text than the limit and the end was cut off. */
    @Column(name = "text_truncated", nullable = false)
    private boolean textTruncated;

    @Enumerated(EnumType.STRING)
    @Column(name = "file_type", length = 10)
    private FileType fileType;

    @Column(name = "original_name", length = 255)
    private String originalName;

    @Column(name = "object_bucket", length = 100)
    private String objectBucket;

    @Column(name = "object_key", columnDefinition = "TEXT")
    private String objectKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private JdStatus status = JdStatus.UPLOADED;

    /** What the AI read from the text; null until the parse succeeds. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "requirements", columnDefinition = "jsonb")
    private Requirements requirements;

    @Column(name = "error_message", length = 1000)
    private String errorMessage;

    @Column(name = "parse_started_at")
    private Instant parseStartedAt;

    /** Plan section 6.1. seniority: INTERN | JUNIOR | MID | SENIOR | LEAD, or null when the JD does not say. */
    public record Requirements(String roleTitle, String seniority, List<SkillRequirement> mustHaveSkills,
                               List<SkillRequirement> niceToHaveSkills, List<String> responsibilities,
                               String domain, String language) {
    }

    /** minYears null when the JD gives no number. */
    public record SkillRequirement(String name, Integer minYears) {
    }
}
