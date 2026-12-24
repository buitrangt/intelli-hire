package org.intellihiregrading.kafka;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.intellihiregrading.dto.AnswerRequest;
import org.intellihiregrading.dto.GradeRequest;
import org.intellihiregrading.dto.GradingResponse;
import org.intellihiregrading.dto.interview.InterviewSessionDetail;
import org.intellihiregrading.dto.kafka.SessionCompletedEvent;
import org.intellihiregrading.service.GradingService;
import org.intellihiregrading.service.InterviewClientService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SessionCompletedConsumerTest {

    @Test
    void gradesAnswersWithTheMatchingQuestionSkillWhenAvailable() throws Exception {
        var detail = new ObjectMapper()
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .readValue("""
                        {
                          "questions": [
                            {"question_id": "q1", "question_text": "New question", "skill_name": "Spring Boot"},
                            {"question_id": "q2", "question_text": "Legacy question"}
                          ],
                          "answers": [
                            {"question_id": "q2", "answer_text": "Legacy answer"},
                            {"question_id": "q1", "answer_text": "New answer"}
                          ]
                        }
                        """, InterviewSessionDetail.class);
        var interviewClient = mock(InterviewClientService.class);
        var gradingService = mock(GradingService.class);
        when(interviewClient.getSessionDetail(1L, "2")).thenReturn(Optional.of(detail));
        when(gradingService.grade(any())).thenReturn(GradingResponse.builder().build());

        new SessionCompletedConsumer(interviewClient, gradingService).onSessionCompleted(
                SessionCompletedEvent.builder().sessionId(1L).userId("2").topic("CV title").build());

        var request = ArgumentCaptor.forClass(GradeRequest.class);
        verify(gradingService).grade(request.capture());
        assertThat(request.getValue().getAnswers()).extracting(AnswerRequest::getSkillName)
                .containsExactly(null, "Spring Boot");
        assertThat(request.getValue().getAnswers()).extracting(AnswerRequest::getQuestionText)
                .containsExactly("Legacy question", "New question");
    }

    @Test
    void sendsSkippedQuestionsWithAnEmptyAnswerSoTheyCountInTheScore() throws Exception {
        var detail = new ObjectMapper()
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .readValue("""
                        {
                          "questions": [
                            {"question_id": "q1", "question_text": "First"},
                            {"question_id": "q2", "question_text": "Skipped", "skill_name": "JPA"}
                          ],
                          "answers": [{"question_id": "q1", "answer_text": "Answer"}]
                        }
                        """, InterviewSessionDetail.class);
        var interviewClient = mock(InterviewClientService.class);
        var gradingService = mock(GradingService.class);
        when(interviewClient.getSessionDetail(1L, "2")).thenReturn(Optional.of(detail));
        when(gradingService.grade(any())).thenReturn(GradingResponse.builder().build());

        new SessionCompletedConsumer(interviewClient, gradingService).onSessionCompleted(
                SessionCompletedEvent.builder().sessionId(1L).userId("2").build());

        var request = ArgumentCaptor.forClass(GradeRequest.class);
        verify(gradingService).grade(request.capture());
        assertThat(request.getValue().getAnswers())
                .extracting(AnswerRequest::getQuestionId, AnswerRequest::getAnswerText,
                        AnswerRequest::getSkillName, AnswerRequest::getMaxScore)
                .containsExactly(tuple("q1", "Answer", null, 10.0), tuple("q2", "", "JPA", 10.0));
    }
}
