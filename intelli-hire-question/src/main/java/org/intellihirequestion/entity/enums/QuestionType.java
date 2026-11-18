package org.aibles.intellihirequestion.entity.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Arrays;

/** Stored and serialised lower-case (technical | behavioral | coding); parsing ignores case. */
public enum QuestionType {
    TECHNICAL("technical"),
    BEHAVIORAL("behavioral"),
    CODING("coding");

    private final String value;

    QuestionType(String value) {
        this.value = value;
    }

    @JsonValue
    public String getValue() {
        return value;
    }

    /** Throws IllegalArgumentException for unknown values (mapped to COM_001 by the handler). */
    @JsonCreator
    public static QuestionType from(String raw) {
        if (raw == null) {
            return null;
        }
        String text = raw.strip();
        return Arrays.stream(values())
                .filter(t -> t.value.equalsIgnoreCase(text))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown question type: " + raw));
    }
}
