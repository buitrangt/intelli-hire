package org.aibles.intellihireresume.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import lombok.Builder;
import lombok.Data;
import org.aibles.intellihireresume.entity.enums.ProficiencyLevel;
import org.aibles.intellihireresume.entity.enums.SkillType;

@Data
@Builder
public class ResumeSkillResponse {

    private String id;
    private String resumeId;
    private String skillId;
    private String skillName;
    private SkillType skillType;
    private ProficiencyLevel proficiencyLevel;
    private BigDecimal yearsExperience;
    private BigDecimal confidenceScore;
    private boolean primary;
    private Instant updatedAt;
}
