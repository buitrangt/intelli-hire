package org.aibles.intellihirequestion.dto.resume;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Copy of resume-service's CandidateProfileResponse (GET /api/v1/resumes/{id}/profile, see
 * docs/services/resume-service.md "Hồ sơ tổng hợp cho question service"). Enums are kept as Strings so a new
 * value on the resume side never breaks parsing here. No contact data by design.
 *
 * @param review null until the user generates a review
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CandidateProfile(
        String resumeId,
        String title,
        String seniority,
        BigDecimal yearsEstimated,
        Integer practiceMonths,
        String codeLevel,
        String codeLevelReason,
        String summary,
        List<TopSkill> topSkills,
        List<SkillItem> skills,
        List<ExperienceItem> experiences,
        List<EducationItem> educations,
        Map<String, Object> signals,
        ReviewDigest review) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TopSkill(String skillId, String name, String type, String category, BigDecimal score) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SkillItem(String name, String type, String category, String proficiencyLevel,
                            BigDecimal yearsExperience, BigDecimal confidence, boolean primary, String evidence) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ExperienceItem(String company, String title, String type, String startDate, String endDate,
                                 boolean current) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record EducationItem(String school, String degree, String field, Integer startYear, Integer endYear) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ReviewDigest(BigDecimal overallScore, List<String> weaknesses, List<ClaimCheck> claimChecks) {
    }

    /** verdict: CONFIRMED | PARTLY | NOT_FOUND. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ClaimCheck(String claim, String repo, String verdict, String evidence) {
    }
}
