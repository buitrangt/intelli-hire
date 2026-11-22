package org.intellihireinterview.exception;

import org.springframework.http.HttpStatus;

/** AI question generation (question-service) failed; no session is created. */
public class QuestionGenerationException extends BaseException {
    public QuestionGenerationException(String message) {
        super(ErrorCode.INT_005.getCode(), message, HttpStatus.BAD_GATEWAY);
    }
}
