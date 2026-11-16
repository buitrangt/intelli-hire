package org.aibles.intellihireresume.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.aibles.intellihireresume.entity.enums.ProficiencyLevel;

@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@Entity
@Table(name = "resume_skills")
public class ResumeSkill extends BaseEntity {

    @Column(name = "resume_id", nullable = false, length = 36, updatable = false)
    private String resumeId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "skill_id", nullable = false)
    private Skill skill;

    @Enumerated(EnumType.STRING)
    @Column(name = "proficiency_level", length = 20)
    private ProficiencyLevel proficiencyLevel;

    @Column(name = "years_experience", precision = 4, scale = 1)
    private BigDecimal yearsExperience;

    /** Filled by the CV parser (0.00-1.00); null for skills the user added by hand. */
    @Column(name = "confidence_score", precision = 3, scale = 2)
    private BigDecimal confidenceScore;

    /** Filled by the CV parser: the CV sentence the skill was found in. */
    @Column(name = "evidence_text", length = 500)
    private String evidenceText;

    @Column(name = "is_primary", nullable = false)
    private boolean primary;
}
