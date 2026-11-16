package org.aibles.intellihirequestion.dto.ai;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

/** The JSON object the model must answer with (see QuestionGenerationAiClient.SYSTEM_PROMPT). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record GeneratedQuestionsAi(List<Item> questions) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Item(String questionText, String questionType, String topic, String difficulty,
                       String rationale, List<String> keywords, String skill) {

        /** CV questions carry no skill. */
        public Item(String questionText, String questionType, String topic, String difficulty, String rationale,
                    List<String> keywords) {
            this(questionText, questionType, topic, difficulty, rationale, keywords, null);
        }
    }
}
