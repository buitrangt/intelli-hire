package org.intellihirequestion.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Data;
import org.intellihirequestion.entity.enums.QuestionType;

/**
 * Item of GET /v1/questions/random. Field names are snake_case on purpose: interview-service's
 * QuestionDto reads question_text / topic_id / difficulty_id, and that existing client is the contract.
 */
@Data
@Builder
public class RandomQuestionResponse {

    private String id;

    @JsonProperty("question_text")
    private String questionText;

    @JsonProperty("question_type")
    private QuestionType questionType;

    @JsonProperty("topic_id")
    private String topicId;

    @JsonProperty("topic_name")
    private String topicName;

    @JsonProperty("difficulty_id")
    private String difficultyId;
}
