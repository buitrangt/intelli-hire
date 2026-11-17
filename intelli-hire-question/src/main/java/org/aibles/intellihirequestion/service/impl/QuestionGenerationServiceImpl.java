package org.aibles.intellihirequestion.service.impl;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aibles.intellihirequestion.client.ResumeProfileClient;
import org.aibles.intellihirequestion.dto.ai.GeneratedQuestionsAi;
import org.aibles.intellihirequestion.dto.request.GenerateQuestionsRequest;
import org.aibles.intellihirequestion.dto.response.DifficultyResponse;
import org.aibles.intellihirequestion.dto.response.GeneratedQuestionResponse;
import org.aibles.intellihirequestion.dto.response.TopicResponse;
import org.aibles.intellihirequestion.dto.resume.CandidateProfile;
import org.aibles.intellihirequestion.dto.resume.PracticeProfile;
import org.aibles.intellihirequestion.dto.resume.PracticeProfile.PracticeItem;
import org.aibles.intellihirequestion.entity.enums.QuestionType;
import org.aibles.intellihirequestion.exception.BaseException;
import org.aibles.intellihirequestion.exception.ErrorCode;
import org.aibles.intellihirequestion.service.DifficultyService;
import org.aibles.intellihirequestion.service.QuestionGenerationService;
import org.aibles.intellihirequestion.service.TopicService;
import org.aibles.intellihirequestion.service.ai.QuestionGenerationAiClient;
import org.springframework.stereotype.Service;

/**
 * Spec section 5.2: resume profile + catalogue -> AI -> map names to ids (case-insensitive) -> not persisted.
 * With jdAnalysisId the profile is the analysis's practice profile and each question carries the practice-plan
 * skill it trains; if the AI fails, approved bank questions matching the plan are returned with fallback=true.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QuestionGenerationServiceImpl implements QuestionGenerationService {

    /** AI problems that the bank fallback covers; resume-service problems (QUE_023..026) do not fall back. */
    static final Set<ErrorCode> AI_FAILURES = Set.of(ErrorCode.QUE_020, ErrorCode.QUE_021, ErrorCode.QUE_022);
    static final int MAX_FOCUS_AREAS = 10;

    private final ResumeProfileClient resumeProfileClient;
    private final TopicService topicService;
    private final DifficultyService difficultyService;
    private final QuestionGenerationAiClient aiClient;
    private final PracticeFallbackPicker fallbackPicker;

    @Override
    public List<GeneratedQuestionResponse> generate(GenerateQuestionsRequest request, String userId) {
        List<DifficultyResponse> difficulties = difficultyService.list();
        Map<String, DifficultyResponse> difficultyByName = byLowerName(difficulties, DifficultyResponse::getName);
        DifficultyResponse forcedDifficulty = forcedDifficulty(request, difficultyByName);
        if (request.forJdAnalysis()) {
            return generateForJd(request, userId, difficulties, difficultyByName, forcedDifficulty);
        }

        CandidateProfile profile = resumeProfileClient.getProfile(request.getResumeId().strip(), userId);
        List<TopicResponse> topics = topicService.list();
        Map<String, TopicResponse> topicByName = byLowerName(topics, TopicResponse::getName);

        GeneratedQuestionsAi answer = aiClient.generate(profile, topics, difficulties, request);
        return toResponses(answer, request, forcedDifficulty, topicByName, difficultyByName, List.of());
    }

    private List<GeneratedQuestionResponse> generateForJd(GenerateQuestionsRequest request, String userId,
                                                          List<DifficultyResponse> difficulties,
                                                          Map<String, DifficultyResponse> difficultyByName,
                                                          DifficultyResponse forcedDifficulty) {
        PracticeProfile profile = resumeProfileClient.getPracticeProfile(request.getJdAnalysisId().strip(), userId);
        List<PracticeItem> plan = profile.practicePlan() == null ? List.of()
                : profile.practicePlan().stream().filter(i -> i != null && i.skill() != null).toList();
        if (request.getFocusAreas() == null || request.getFocusAreas().isEmpty()) {
            // Plan section 7 phase 5: focusAreas = the practice-plan items.
            request.setFocusAreas(plan.stream().map(QuestionGenerationServiceImpl::focusArea).distinct()
                    .limit(MAX_FOCUS_AREAS).toList());
        }
        List<TopicResponse> topics = topicService.list();
        Map<String, TopicResponse> topicByName = byLowerName(topics, TopicResponse::getName);
        try {
            GeneratedQuestionsAi answer = aiClient.generateForPractice(profile, topics, difficulties, request);
            return toResponses(answer, request, forcedDifficulty, topicByName, difficultyByName, plan);
        } catch (BaseException e) {
            if (!AI_FAILURES.contains(e.getErrorCode())) {
                throw e;
            }
            List<GeneratedQuestionResponse> fallback = fallbackPicker.pick(plan, request.countOrDefault(),
                    request.getQuestionType(), forcedDifficulty, topics, difficulties);
            log.warn("AI practice questions failed ({}) for analysis {}; {} bank questions as fallback",
                    e.getErrorCode(), profile.analysisId(), fallback.size());
            if (fallback.isEmpty()) {
                throw e;
            }
            return fallback;
        }
    }

    private static List<GeneratedQuestionResponse> toResponses(GeneratedQuestionsAi answer,
                                                               GenerateQuestionsRequest request,
                                                               DifficultyResponse forcedDifficulty,
                                                               Map<String, TopicResponse> topicByName,
                                                               Map<String, DifficultyResponse> difficultyByName,
                                                               List<PracticeItem> plan) {
        List<GeneratedQuestionResponse> questions = answer.questions().stream()
                .filter(Objects::nonNull)
                .filter(item -> item.questionText() != null && !item.questionText().isBlank())
                .limit(request.countOrDefault())
                .map(item -> toResponse(item, request.getQuestionType(), forcedDifficulty, topicByName,
                        difficultyByName, plan))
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
                                                        Map<String, DifficultyResponse> difficultyByName,
                                                        List<PracticeItem> plan) {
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
                .skill(planSkill(item, plan))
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

    static String lower(String value) {
        return value.strip().toLowerCase(Locale.ROOT);
    }

    private static String strip(String value) {
        return value == null ? null : value.strip();
    }

    /** "Kafka (Kafka consumer groups)", cut to the 100 characters a focus area may have. */
    static String focusArea(PracticeItem item) {
        String text = item.topic() == null || item.topic().isBlank() ? item.skill().strip()
                : item.skill().strip() + " (" + item.topic().strip() + ")";
        return text.length() <= 100 ? text : text.substring(0, 100);
    }

    /**
     * The plan's own spelling of the skill the model named; when the model named none or another one, the
     * plan item whose skill or topic matches the question topic; otherwise what the model said (null outside JD practice).
     */
    static String planSkill(GeneratedQuestionsAi.Item item, List<PracticeItem> plan) {
        if (plan.isEmpty()) {
            return strip(item.skill());
        }
        if (item.skill() != null) {
            Optional<String> same = plan.stream().map(PracticeItem::skill)
                    .filter(s -> lower(s).equals(lower(item.skill()))).findFirst();
            if (same.isPresent()) {
                return same.get();
            }
        }
        if (item.topic() != null) {
            String topic = lower(item.topic());
            Optional<String> byTopic = plan.stream()
                    .filter(p -> lower(p.skill()).equals(topic) || (p.topic() != null && lower(p.topic()).equals(topic)))
                    .map(PracticeItem::skill).findFirst();
            if (byTopic.isPresent()) {
                return byTopic.get();
            }
        }
        return strip(item.skill());
    }
}
