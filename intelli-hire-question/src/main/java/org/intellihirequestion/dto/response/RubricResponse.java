package org.aibles.intellihirequestion.dto.response;

import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class RubricResponse {

    private String id;
    private String questionId;
    private String criteria;
    private List<String> keywords;
    private List<String> commonMistakes;
    private List<String> hints;
    private String exampleAnswer;
    private int maxScore;
    private Instant lastUpdatedAt;
}
