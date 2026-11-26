package org.intellihiregrading.entity;

import jakarta.persistence.*;
import lombok.*;
import org.intellihiregrading.entity.enums.GradingStatus;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "grading_sessions")
public class GradingSession extends BaseEntity {

    @Column(name = "session_id", nullable = false, unique = true, updatable = false)
    private String sessionId;

    @Column(name = "user_id", nullable = false, updatable = false)
    private String userId;

    @Column(name = "topic")
    private String topic;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    @Builder.Default
    private GradingStatus status = GradingStatus.PROCESSING;

    @Column(name = "total_questions")
    private Integer totalQuestions;

    @Column(name = "graded_count")
    @Builder.Default
    private Integer gradedCount = 0;

    /** Graded answer by answer while the interview ran; the end-of-session event then only completes it. */
    @Column(name = "incremental", nullable = false)
    @Builder.Default
    private boolean incremental = false;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;
}
