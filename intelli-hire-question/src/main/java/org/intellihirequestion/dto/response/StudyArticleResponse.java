package org.aibles.intellihirequestion.dto.response;

import java.time.Instant;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class StudyArticleResponse {

    private String id;
    private String topicId;
    private String difficultyId;
    private String title;
    private String url;
    private String source;
    private Instant createdAt;
    private Instant lastUpdatedAt;
}
