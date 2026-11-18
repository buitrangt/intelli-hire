package org.aibles.intellihireresume.dto.ai;

import java.math.BigDecimal;
import java.util.List;

/**
 * What the AI must return for a CV (the JSON shape is spelled out in AiResumeParser's prompt).
 * Every field may be null: the writer validates and drops what does not fit the tables.
 */
public record ParsedResume(
        Contact contact,
        List<Experience> experiences,
        List<Education> educations,
        List<Skill> skills,
        String summary,
        String codeLevel,
        String codeLevelReason) {

    public record Contact(String fullName, String email, String phone, String location, String linkedinUrl) {
    }

    /** Dates as "YYYY-MM" or "YYYY". */
    public record Experience(String company, String title, String startDate, String endDate, Boolean current,
                             String type) {
    }

    public record Education(String school, String degree, String field, Integer startYear, Integer endYear) {
    }

    /** type TECHNICAL|TOOL|SOFT, proficiencyLevel BEGINNER..EXPERT, confidence 0..1. */
    public record Skill(String name, String type, String proficiencyLevel, BigDecimal yearsExperience,
                        BigDecimal confidence, String evidence, Boolean primary) {
    }
}
