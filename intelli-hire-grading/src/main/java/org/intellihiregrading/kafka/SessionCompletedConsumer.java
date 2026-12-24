package org.intellihiregrading.kafka;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.intellihiregrading.dto.AnswerRequest;
import org.intellihiregrading.dto.GradeRequest;
import org.intellihiregrading.dto.GradingResponse;
import org.intellihiregrading.dto.interview.InterviewSessionDetail;
import org.intellihiregrading.dto.kafka.SessionCompletedEvent;
import org.intellihiregrading.service.GradingService;
import org.intellihiregrading.service.InterviewClientService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class SessionCompletedConsumer {

    private final InterviewClientService interviewClientService;
    private final GradingService gradingService;

    @KafkaListener(
            topics = "${kafka.topics.session-completed}",
            groupId = "grading-service",
            containerFactory = "sessionCompletedListenerFactory"
    )
    public void onSessionCompleted(SessionCompletedEvent event) {
        log.info("Received session_completed event: sessionId={}, userId={}, topic={}",
                event.getSessionId(), event.getUserId(), event.getTopic());

        // 1. Fetch full session detail from Interview Service
        InterviewSessionDetail detail = interviewClientService
                .getSessionDetail(event.getSessionId(), event.getUserId())
                .orElseThrow(() -> new RuntimeException(
                        "Could not fetch session detail from Interview Service: sessionId=" + event.getSessionId()));

        if (detail.getAnswers() == null || detail.getAnswers().isEmpty()) {
            log.warn("Session has no answers to grade: sessionId={}", event.getSessionId());
            return;
        }

        // 2. Map questions by questionId for quick lookup
        Map<String, InterviewSessionDetail.QuestionLogDto> questionsById = detail.getQuestions() != null
                ? detail.getQuestions().stream()
                    .collect(Collectors.toMap(
                            InterviewSessionDetail.QuestionLogDto::getQuestionId,
                            question -> question,
                            (a, b) -> a))
                : Map.of();

        // 3. Build GradeRequest from Interview data
        List<AnswerRequest> answers = new ArrayList<>();
        for (InterviewSessionDetail.AnswerDto answer : detail.getAnswers()) {
            var question = questionsById.get(answer.getQuestionId());
            answers.add(AnswerRequest.builder()
                    .questionId(answer.getQuestionId())
                    .questionText(question != null ? question.getQuestionText() : "")
                    .answerText(answer.getAnswerText())
                    .skillName(question != null ? question.getSkillName() : null)
                    .maxScore(10.0)
                    .build());
        }

        // Skipped questions go in with an empty answer: they score 0 and count in the session's max score.
        Set<String> answeredIds = answers.stream().map(AnswerRequest::getQuestionId).collect(Collectors.toSet());
        questionsById.values().stream()
                .filter(question -> !answeredIds.contains(question.getQuestionId()))
                .sorted(Comparator.comparing(InterviewSessionDetail.QuestionLogDto::getQuestionOrder,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .forEach(question -> answers.add(AnswerRequest.builder()
                        .questionId(question.getQuestionId())
                        .questionText(question.getQuestionText())
                        .answerText("")
                        .skillName(question.getSkillName())
                        .maxScore(10.0)
                        .build()));

        GradeRequest gradeRequest = GradeRequest.builder()
                .sessionId(String.valueOf(event.getSessionId()))
                .userId(event.getUserId())
                .topic(event.getTopic())
                .language(detail.getLanguage())
                .answers(answers)
                .build();

        // 4. Grade — exceptions propagate to Kafka error handler for retry
        GradingResponse response = gradingService.grade(gradeRequest);

        log.info("Kafka grading completed: sessionId={}, status={}, totalScore={}/{}",
                event.getSessionId(),
                response.getStatus(),
                response.getTotalScore(),
                response.getMaxScore());
    }
}
