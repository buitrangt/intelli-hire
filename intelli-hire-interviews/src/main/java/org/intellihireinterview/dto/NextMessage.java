package org.intellihireinterview.dto;

import lombok.Data;

/** The candidate is done reading the feedback of {@code questionId} and wants the next question. */
@Data
public class NextMessage {
    private String questionId;
}
