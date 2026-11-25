package org.intellihireinterview.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class QuestionMessage {
    private String type;          // "QUESTION" | "FEEDBACK" | "SESSION_END" | "ERROR"
    private String questionId;
    private String questionText;
    private Integer questionOrder;
    private Integer totalQuestions;

    // FEEDBACK only: the grade of the answer just given.
    private Double score;
    private Double maxScore;
    private String feedback;
    private String sampleAnswer;
    /** FEEDBACK only: headline, criteria, improvements, tips and the sectioned sample (snake_case keys). */
    private java.util.Map<String, Object> evaluation;
    /** FEEDBACK only: true when the answer could not be graded now (it is graded again when the session ends). */
    private Boolean gradingFailed;
}
