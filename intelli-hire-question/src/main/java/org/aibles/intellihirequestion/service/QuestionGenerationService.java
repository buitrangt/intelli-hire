package org.aibles.intellihirequestion.service;

import java.util.List;
import org.aibles.intellihirequestion.dto.request.GenerateQuestionsRequest;
import org.aibles.intellihirequestion.dto.response.GeneratedQuestionResponse;

public interface QuestionGenerationService {

    /**
     * Writes interview questions with AI for the caller's CV (resumeId) or for a completed CV-vs-JD analysis
     * (jdAnalysisId, each question tagged with the practice-plan skill); nothing is saved.
     * QUE_024 / QUE_025 / QUE_026 / QUE_023 for resume-service problems, QUE_003 for an unknown difficultyName,
     * QUE_020 / QUE_021 / QUE_022 for AI problems. With jdAnalysisId an AI problem returns matching bank
     * questions marked fallback=true instead, and fails only when the bank has none.
     */
    List<GeneratedQuestionResponse> generate(GenerateQuestionsRequest request, String userId);
}
