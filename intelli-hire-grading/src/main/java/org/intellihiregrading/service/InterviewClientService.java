package org.intellihiregrading.service;

import org.intellihiregrading.dto.interview.InterviewSessionDetail;

import java.util.Optional;

public interface InterviewClientService {

    Optional<InterviewSessionDetail> getSessionDetail(Long sessionId, String userId);
}
