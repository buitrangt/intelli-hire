package org.intellihirequestion.dto.resume;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.util.List;

/**
 * Copy of resume-service's PracticeProfileResponse (GET /api/v1/jd-analyses/{id}/practice-profile, see
 * docs/services/resume-service.md). Enums are Strings so a new value on the resume side never breaks parsing.
 * No contact data and no raw JD / CV text by design.
 *
 * @param candidate the CV profile; null when that CV was never parsed
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PracticeProfile(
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
        CandidateProfile candidate) {

    /** seniority: INTERN | JUNIOR | MID | SENIOR | LEAD or null. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Requirements(String roleTitle, String seniority, List<SkillRequirement> mustHaveSkills,
                               List<SkillRequirement> niceToHaveSkills, List<String> responsibilities,
                               String domain, String language) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SkillRequirement(String name, Integer minYears) {
    }

    /** A strength: in the CV and asked by the JD. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record MatchedSkill(String skill, String evidence) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record MissingSkill(String skill, boolean required) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record WeakSkill(String skill, String reason) {
    }

    /** priority 1 (first) to 5; questionTypes from technical / behavioral / coding; difficulty EASY|MEDIUM|HARD. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PracticeItem(String skill, String topic, Integer priority, String reason, List<String> questionTypes,
                               String difficulty) {
    }
}
