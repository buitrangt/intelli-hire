package org.intellihireinterview.service;

import org.intellihireinterview.dto.SubmitAnswerRequest;

public interface AnswerService {
    void submitAnswer(Long sessionId, String userId, SubmitAnswerRequest request);
}
