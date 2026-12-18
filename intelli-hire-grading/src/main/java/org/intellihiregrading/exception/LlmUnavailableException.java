package org.intellihiregrading.exception;

import org.springframework.http.HttpStatus;

/** The LLM did not produce a usable grade for an answer. */
public class LlmUnavailableException extends BaseException {
    public LlmUnavailableException() {
        super(ErrorCode.GRD_006, HttpStatus.BAD_GATEWAY);
    }
}
