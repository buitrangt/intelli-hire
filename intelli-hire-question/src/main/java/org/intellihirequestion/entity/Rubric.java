package org.aibles.intellihirequestion.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.List;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@Entity
@Table(name = "rubrics")
public class Rubric extends BaseEntity {

    public static final int DEFAULT_MAX_SCORE = 10;

    @Column(name = "question_id", nullable = false, length = 36, updatable = false)
    private String questionId;

    @Column(name = "criteria", nullable = false, columnDefinition = "TEXT")
    private String criteria;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "keywords", columnDefinition = "jsonb")
    private List<String> keywords;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "common_mistakes", columnDefinition = "jsonb")
    private List<String> commonMistakes;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "hints", columnDefinition = "jsonb")
    private List<String> hints;

    @Column(name = "example_answer", columnDefinition = "TEXT")
    private String exampleAnswer;

    @Column(name = "max_score", nullable = false)
    @Builder.Default
    private int maxScore = DEFAULT_MAX_SCORE;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean active = true;
}
