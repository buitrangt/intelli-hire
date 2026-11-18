package org.aibles.intellihireresume.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lombok.Data;
import org.aibles.intellihireresume.entity.enums.ProficiencyLevel;
import org.aibles.intellihireresume.entity.enums.SkillType;

/**
 * Send {@code skillId} to pick a skill from the catalogue, or {@code skillName} to type one.
 * A typed name that is not in the catalogue yet is added to it, so any role (game, mobile,
 * design...) works without a migration.
 */
@Data
public class ResumeSkillRequest {

    @Size(max = 36)
    private String skillId;

    @Size(max = 100)
    private String skillName;

    /** Only used when {@code skillName} creates a new catalogue skill; defaults to TECHNICAL. */
    private SkillType skillType;

    private ProficiencyLevel proficiencyLevel;

    @DecimalMin("0.0")
    @DecimalMax("50.0")
    @Digits(integer = 2, fraction = 1)
    private BigDecimal yearsExperience;

    private boolean primary;
}
