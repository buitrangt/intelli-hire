package org.aibles.intellihireresume.entity.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Weight is used later when the skill profile scores a resume. */
@Getter
@RequiredArgsConstructor
public enum SkillType {
    TECHNICAL(3),
    TOOL(2),
    SOFT(1);

    private final int weight;
}
