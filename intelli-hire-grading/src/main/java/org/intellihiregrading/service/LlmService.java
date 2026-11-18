package org.intellihiregrading.service;

import org.intellihiregrading.dto.openrouter.LlmGradingResult;

public interface LlmService {
    LlmGradingResult grade(String prompt);
}
