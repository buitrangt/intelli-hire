package org.intellihireresume.dto.response;

import java.math.BigDecimal;
import java.time.Instant;

/** One COMPLETED CV-vs-JD analysis of a CV, with the JD's title and company, for pickers in the UI. */
public record CompletedJdAnalysisResponse(
        String analysisId,
        String jobDescriptionId,
        String jobTitle,
        String companyName,
        BigDecimal matchScore,
        Instant finishedAt) {
}
