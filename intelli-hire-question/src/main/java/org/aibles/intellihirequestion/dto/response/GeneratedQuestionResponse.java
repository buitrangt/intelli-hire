package org.aibles.intellihirequestion.dto.response;

import java.util.List;
import lombok.Builder;
import lombok.Data;
import org.aibles.intellihirequestion.entity.enums.QuestionType;

/**
 * One generated question (not persisted). topicId / difficultyId are null when the model named a topic or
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
    /** Points a good answer mentions; handy to pre-fill a rubric (a bank question: its rubric keywords). */
    private List<String> keywords;
    /** JD practice only: the practice-plan skill this question trains. */
    private String skill;
    /** Rubric hints of a bank question (fallback only). */
    private List<String> hints;
    /** Bank question id (fallback only); null for an AI-written question. */
    private String questionId;
    /**
     * True when the AI failed and this question was picked from the approved bank by matching a practice-plan
     * skill or topic to a tag or topic name.
     */
    private boolean fallback;
}
