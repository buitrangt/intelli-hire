package org.aibles.intellihireresume.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Data;
import org.aibles.intellihireresume.entity.ResumeReview.ClaimCheck;
import org.aibles.intellihireresume.entity.ResumeReview.Sections;

@Data
@Builder
public class ResumeReviewResponse {

    private String id;
    private String resumeId;
    private BigDecimal overallScore;
    private Sections sections;
    private List<String> strengths;
    private List<String> weaknesses;
    private List<String> priorityActions;
    private List<ClaimCheck> claimChecks;
    private Instant createdAt;
    private Instant updatedAt;
}
