package org.aibles.intellihirequestion.service;

import java.util.List;
import org.aibles.intellihirequestion.dto.request.GenerateQuestionsRequest;
import org.aibles.intellihirequestion.dto.response.GeneratedQuestionResponse;

public interface QuestionGenerationService {

    /**
     * Writes interview questions for the caller's CV with AI; nothing is saved.
     * QUE_024 / QUE_023 for resume-service problems, QUE_020 / QUE_021 / QUE_022 for AI problems,
     * QUE_003 for an unknown difficultyName.
     */
    List<GeneratedQuestionResponse> generate(GenerateQuestionsRequest request, String userId);
}
