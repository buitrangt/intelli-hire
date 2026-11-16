package org.aibles.intellihireresume.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Data;
import org.aibles.intellihireresume.entity.ResumeSkillProfile.Signals;
import org.aibles.intellihireresume.entity.ResumeSkillProfile.TopSkill;
import org.aibles.intellihireresume.entity.enums.CodeLevel;
import org.aibles.intellihireresume.entity.enums.SeniorityLevel;

@Data
@Builder
public class SkillProfileResponse {

    private String id;
    private String resumeId;
    private List<TopSkill> topSkills;
    private BigDecimal yearsEstimated;
    private SeniorityLevel seniority;
    private String summary;
    private int practiceMonths;
    private CodeLevel codeLevel;
    private String codeLevelReason;
    private Signals signals;
    private Instant updatedAt;
}
