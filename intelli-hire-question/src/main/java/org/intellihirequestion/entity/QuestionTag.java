package org.aibles.intellihirequestion.entity;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.aibles.intellihirequestion.entity.key.QuestionTagId;

/** Join row only; no audit columns and no JPA relationships. */
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "question_tags")
public class QuestionTag {

    @EmbeddedId
    private QuestionTagId id;

    public static QuestionTag of(String questionId, String tagId) {
        return new QuestionTag(new QuestionTagId(questionId, tagId));
    }
}
