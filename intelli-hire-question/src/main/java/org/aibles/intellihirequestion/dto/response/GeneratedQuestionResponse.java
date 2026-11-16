package org.aibles.intellihirequestion.dto.response;

import java.util.List;
import lombok.Builder;
import lombok.Data;
import org.aibles.intellihirequestion.entity.enums.QuestionType;

/**
 * One AI-generated question (not persisted). topicId / difficultyId are null when the model named a topic or
 * difficulty that is not in the catalogue; topicName / difficultyName keep what it said.
 */
@Data
@Builder
public class GeneratedQuestionResponse {

    private String questionText;
    private QuestionType questionType;
    private String topicId;
    private String topicName;
    private String difficultyId;
    private String difficultyName;
    /** Why this question fits the CV (e.g. which unverified claim it probes). */
    private String rationale;
    /** Points a good answer mentions; handy to pre-fill a rubric. */
    private List<String> keywords;
}
