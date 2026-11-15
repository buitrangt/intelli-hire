package org.aibles.intellihireresume.entity.enums;

import java.math.BigDecimal;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Level by years of experience: [minYears, next level's minYears). */
@Getter
@RequiredArgsConstructor
public enum SeniorityLevel {
    JUNIOR(0),
    MID(2),
    SENIOR(5),
    LEAD(8),
    PRINCIPAL(12);

    private final int minYears;

    public static SeniorityLevel fromYears(BigDecimal years) {
        SeniorityLevel result = JUNIOR;
        for (SeniorityLevel level : values()) {
            if (years != null && years.compareTo(BigDecimal.valueOf(level.minYears)) >= 0) {
                result = level;
            }
        }
        return result;
    }
}
