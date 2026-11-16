package org.aibles.intellihireresume.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.aibles.intellihireresume.entity.ResumeReview.ClaimCheck;
import org.aibles.intellihireresume.entity.ResumeSkillProfile.Signals;
import org.aibles.intellihireresume.entity.ResumeSkillProfile.TopSkill;
import org.aibles.intellihireresume.entity.enums.CodeLevel;
import org.aibles.intellihireresume.entity.enums.ExperienceType;
import org.aibles.intellihireresume.entity.enums.SeniorityLevel;

/**
 * Everything question service needs to write interview questions for one CV, in one call.
 * No contact data (name, email, phone): questions never need it.
 *
 * @param review null until the user generates a review; its NOT_FOUND / PARTLY claim checks are good probe topics
 */
public record CandidateProfileResponse(
        String resumeId,
        String title,
        SeniorityLevel seniority,
        BigDecimal yearsEstimated,
        int practiceMonths,
        CodeLevel codeLevel,
        String codeLevelReason,
        String summary,
        List<TopSkill> topSkills,
        List<SkillItem> skills,
        List<ExperienceItem> experiences,
        List<EducationItem> educations,
        Signals signals,
        ReviewDigest review) {

    public record SkillItem(String name, String type, String category, String proficiencyLevel,
                            BigDecimal yearsExperience, BigDecimal confidence, boolean primary, String evidence) {
    }

    public record ExperienceItem(String company, String title, ExperienceType type, LocalDate startDate,
                                 LocalDate endDate, boolean current) {
    }

    public record EducationItem(String school, String degree, String field, Integer startYear, Integer endYear) {
    }

    public record ReviewDigest(BigDecimal overallScore, List<String> weaknesses, List<ClaimCheck> claimChecks) {
    }
}
