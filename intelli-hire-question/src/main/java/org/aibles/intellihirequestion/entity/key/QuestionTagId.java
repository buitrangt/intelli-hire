package org.aibles.intellihirequestion.entity.key;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Embeddable
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class QuestionTagId implements Serializable {

    @Column(name = "question_id", length = 36)
    private String questionId;

    @Column(name = "tag_id", length = 36)
    private String tagId;
}
