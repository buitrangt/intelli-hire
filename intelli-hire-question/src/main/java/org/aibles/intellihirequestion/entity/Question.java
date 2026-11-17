package org.aibles.intellihirequestion.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.aibles.intellihirequestion.entity.converter.QuestionTypeConverter;
import org.aibles.intellihirequestion.entity.enums.QuestionStatus;
import org.aibles.intellihirequestion.entity.enums.QuestionType;

@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@Entity
@Table(name = "questions")
public class Question extends BaseEntity {

    @Column(name = "topic_id", nullable = false, length = 36)
    private String topicId;

    @Column(name = "difficulty_id", nullable = false, length = 36)
    private String difficultyId;

    @Column(name = "question_text", nullable = false, columnDefinition = "TEXT")
    private String questionText;

    @Convert(converter = QuestionTypeConverter.class)
    @Column(name = "question_type", nullable = false, length = 20)
    private QuestionType questionType;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean active = true;

    /** Same default as the DB column, so a new question always enters the moderation queue. */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private QuestionStatus status = QuestionStatus.PENDING;

    @Column(name = "submitted_by", length = 100)
    private String submittedBy;

    @Column(name = "submitted_by_id", length = 64)
    private String submittedById;

    @Column(name = "rejection_reason", columnDefinition = "TEXT")
    private String rejectionReason;
}
