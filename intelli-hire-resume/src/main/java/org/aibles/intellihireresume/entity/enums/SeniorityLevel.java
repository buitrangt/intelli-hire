package org.aibles.intellihireresume.entity.enums;

import java.math.BigDecimal;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Level of a candidate. INTERN = no job yet (only personal projects or internships), whatever the project time;
 * otherwise by years of work experience: [minYears, next level's minYears).
 */
@Getter
@RequiredArgsConstructor
public enum SeniorityLevel {
    INTERN(0),
    JUNIOR(0),
    MID(2),
    SENIOR(5),
    LEAD(8),
    PRINCIPAL(12);

    private final int minYears;

    /** For a candidate who has had a job; never returns INTERN. */
    public static SeniorityLevel fromYears(BigDecimal years) {
        SeniorityLevel result = JUNIOR;
        for (SeniorityLevel level : values()) {
            if (level != INTERN && years != null && years.compareTo(BigDecimal.valueOf(level.minYears)) >= 0) {
                result = level;
            }
        }
        return result;
    }
}
