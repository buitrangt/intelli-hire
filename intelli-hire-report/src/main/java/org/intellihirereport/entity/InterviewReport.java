package org.intellihirereport.entity;

import jakarta.persistence.*;
import lombok.*;
import org.intellihirereport.entity.enums.ReportStatus;
import org.intellihirereport.entity.enums.ReportGenerationStatus;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@DynamicUpdate
@Table(name = "interview_reports")
public class InterviewReport extends BaseEntity {

    @Column(name = "session_id", nullable = false, unique = true, updatable = false)
    private String sessionId;

    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    @Column(name = "topic")
    private String topic;

    @Column(name = "total_score")
    private Double totalScore;

    @Column(name = "max_score")
    private Double maxScore;

    @Column(name = "summary", columnDefinition = "TEXT")
    private String summary;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "roadmap_json", columnDefinition = "jsonb")
    private String roadmapJson;

    @Enumerated(EnumType.STRING)
    @Column(name = "generation_status", nullable = false, length = 16)
    @Builder.Default
    private ReportGenerationStatus generationStatus = ReportGenerationStatus.NOT_REQUESTED;

    @Column(name = "generation_attempts", nullable = false)
    private int generationAttempts;

    @Column(name = "generation_due_at")
    private Instant generationDueAt;

    @Column(name = "generation_token", length = 36)
    private String generationToken;

    @Column(name = "total_questions")
    private Integer totalQuestions;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    @Builder.Default
    private ReportStatus status = ReportStatus.COMPLETED;
}
