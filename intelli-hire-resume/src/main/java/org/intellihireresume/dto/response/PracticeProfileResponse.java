package org.intellihireresume.dto.response;

import java.math.BigDecimal;
import java.util.List;
import org.intellihireresume.entity.JdAnalysis.MatchedSkill;
import org.intellihireresume.entity.JdAnalysis.MissingSkill;
import org.intellihireresume.entity.JdAnalysis.PracticeItem;
import org.intellihireresume.entity.JdAnalysis.WeakSkill;
import org.intellihireresume.entity.JobDescription.Requirements;

/**
 * GET /jd-analyses/{id}/practice-profile: what question service needs to write practice questions for one
 * completed JD analysis, in one call. No contact data, no raw JD or CV text.
 *
 * @param candidate the CV profile (same as GET /resumes/{id}/profile); null when the CV was never parsed
 */
public record PracticeProfileResponse(
        String analysisId,
        String jobDescriptionId,
        String resumeId,
        String jobTitle,
        String companyName,
        Requirements requirements,
        BigDecimal matchScore,
        List<MatchedSkill> matchedSkills,
        List<MissingSkill> missingSkills,
        List<WeakSkill> weakSkills,
        List<PracticeItem> practicePlan,
        String summary,
        CandidateProfileResponse candidate) {
}
