package org.aibles.intellihirequestion.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@Entity
@Table(name = "study_articles")
public class StudyArticle extends BaseEntity {

    @Column(name = "topic_id", nullable = false, length = 36)
    private String topicId;

    @Column(name = "difficulty_id", length = 36)
    private String difficultyId;

    @Column(name = "title", nullable = false, length = 255)
    private String title;

    @Column(name = "url", nullable = false, length = 1000)
    private String url;

    @Column(name = "source", length = 100)
    private String source;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean active = true;
}
