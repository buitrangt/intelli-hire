package org.intellihireresume.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Data;
import org.intellihireresume.entity.JdAnalysis.MatchedSkill;
import org.intellihireresume.entity.JdAnalysis.MissingSkill;
import org.intellihireresume.entity.JdAnalysis.PracticeItem;
import org.intellihireresume.entity.JdAnalysis.WeakSkill;
import org.intellihireresume.entity.enums.JdAnalysisStatus;

/** The FE polls this until status is COMPLETED or FAILED. */
@Data
@Builder
public class JdAnalysisResponse {

    private String id;
    private String jobDescriptionId;
    private String resumeId;
    private JdAnalysisStatus status;
    private BigDecimal matchScore;
    private List<MatchedSkill> matchedSkills;
    private List<MissingSkill> missingSkills;
    private List<WeakSkill> weakSkills;
    private List<PracticeItem> practicePlan;
    private String summary;
    private String aiModel;
    private String errorMessage;
    private Instant startedAt;
    private Instant finishedAt;
    private Instant createdAt;
    private Instant updatedAt;
}
