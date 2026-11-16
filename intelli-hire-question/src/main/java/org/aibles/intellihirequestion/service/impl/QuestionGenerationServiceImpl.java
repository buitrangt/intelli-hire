package org.aibles.intellihirequestion.service.impl;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.aibles.intellihirequestion.client.ResumeProfileClient;
import org.aibles.intellihirequestion.dto.ai.GeneratedQuestionsAi;
import org.aibles.intellihirequestion.dto.request.GenerateQuestionsRequest;
import org.aibles.intellihirequestion.dto.response.DifficultyResponse;
import org.aibles.intellihirequestion.dto.response.GeneratedQuestionResponse;
import org.aibles.intellihirequestion.dto.response.TopicResponse;
import org.aibles.intellihirequestion.dto.resume.CandidateProfile;
import org.aibles.intellihirequestion.entity.enums.QuestionType;
import org.aibles.intellihirequestion.exception.BaseException;
import org.aibles.intellihirequestion.exception.ErrorCode;
import org.aibles.intellihirequestion.service.DifficultyService;
import org.aibles.intellihirequestion.service.QuestionGenerationService;
import org.aibles.intellihirequestion.service.TopicService;
import org.aibles.intellihirequestion.service.ai.QuestionGenerationAiClient;
import org.springframework.stereotype.Service;

/** Spec section 5.2: resume profile + catalogue -> AI -> map names to ids (case-insensitive) -> not persisted. */
@Service
@RequiredArgsConstructor
public class QuestionGenerationServiceImpl implements QuestionGenerationService {

    private final ResumeProfileClient resumeProfileClient;
    private final TopicService topicService;
    private final DifficultyService difficultyService;
    private final QuestionGenerationAiClient aiClient;

    @Override
    public List<GeneratedQuestionResponse> generate(GenerateQuestionsRequest request, String userId) {
        List<DifficultyResponse> difficulties = difficultyService.list();
        Map<String, DifficultyResponse> difficultyByName = byLowerName(difficulties, DifficultyResponse::getName);
        DifficultyResponse forcedDifficulty = forcedDifficulty(request, difficultyByName);

        CandidateProfile profile = resumeProfileClient.getProfile(request.getResumeId().strip(), userId);
        List<TopicResponse> topics = topicService.list();
        Map<String, TopicResponse> topicByName = byLowerName(topics, TopicResponse::getName);

        GeneratedQuestionsAi answer = aiClient.generate(profile, topics, difficulties, request);
        List<GeneratedQuestionResponse> questions = answer.questions().stream()
                .filter(Objects::nonNull)
                .filter(item -> item.questionText() != null && !item.questionText().isBlank())
                .limit(request.countOrDefault())
                .map(item -> toResponse(item, request.getQuestionType(), forcedDifficulty, topicByName, difficultyByName))
                .toList();
        if (questions.isEmpty()) {
            throw new BaseException(ErrorCode.QUE_022);
        }
        return questions;
    }

    private static DifficultyResponse forcedDifficulty(GenerateQuestionsRequest request,
                                                       Map<String, DifficultyResponse> difficultyByName) {
        String name = request.getDifficultyName();
        if (name == null || name.isBlank()) {
            return null;
        }
        return Optional.ofNullable(difficultyByName.get(lower(name)))
                .orElseThrow(() -> new BaseException(ErrorCode.QUE_003));
    }

    private static GeneratedQuestionResponse toResponse(GeneratedQuestionsAi.Item item, QuestionType requiredType,
                                                        DifficultyResponse forcedDifficulty,
                                                        Map<String, TopicResponse> topicByName,
                                                        Map<String, DifficultyResponse> difficultyByName) {
        TopicResponse topic = item.topic() == null ? null : topicByName.get(lower(item.topic()));
        DifficultyResponse difficulty = forcedDifficulty != null ? forcedDifficulty
                : item.difficulty() == null ? null : difficultyByName.get(lower(item.difficulty()));
        return GeneratedQuestionResponse.builder()
                .questionText(item.questionText().strip())
                .questionType(requiredType != null ? requiredType : parseType(item.questionType()))
                .topicId(topic == null ? null : topic.getId())
                .topicName(topic == null ? strip(item.topic()) : topic.getName())
                .difficultyId(difficulty == null ? null : difficulty.getId())
                .difficultyName(difficulty == null ? strip(item.difficulty()) : difficulty.getName())
                .rationale(strip(item.rationale()))
                .keywords(item.keywords() == null ? List.of() : item.keywords().stream()
                        .filter(k -> k != null && !k.isBlank()).map(String::strip).toList())
                .build();
    }

    /** An unknown or missing type from the model falls back to technical rather than failing the whole call. */
    private static QuestionType parseType(String raw) {
        try {
            return raw == null ? QuestionType.TECHNICAL : QuestionType.from(raw);
        } catch (IllegalArgumentException unknown) {
            return QuestionType.TECHNICAL;
        }
    }

    private static <T> Map<String, T> byLowerName(List<T> items, Function<T, String> name) {
        return items.stream().collect(Collectors.toMap(i -> lower(name.apply(i)), Function.identity(), (a, b) -> a));
    }

    private static String lower(String value) {
        return value.strip().toLowerCase(Locale.ROOT);
    }

    private static String strip(String value) {
        return value == null ? null : value.strip();
    }
}
