package org.aibles.intellihirereport.kafka;

import org.aibles.intellihirereport.dto.CreateReportRequest;
import org.aibles.intellihirereport.dto.ReportResponse;
import org.aibles.intellihirereport.dto.kafka.GradingCompletedEvent;
import org.aibles.intellihirereport.service.ReportService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GradingCompletedConsumerTest {

    @Mock
    private ReportService reportService;

    @InjectMocks
    private GradingCompletedConsumer consumer;

    @Test
    @DisplayName("onGradingCompleted - successful processing converts event to CreateReportRequest")
    void onGradingCompleted_success() {
        GradingCompletedEvent event = GradingCompletedEvent.builder()
                .sessionId("sess-100")
                .userId("123")
                .topic("Microservices")
                .questionScores(List.of(
                        GradingCompletedEvent.QuestionScoreEvent.builder()
                                .questionId("q-1")
                                .questionText("What is Eureka?")
                                .answerText("Service Discovery")
                                .score(9.0)
                                .maxScore(10.0)
                                .feedback("Accurate")
                                .skillName("Cloud")
                                .build()
                ))
                .build();

        when(reportService.create(any(CreateReportRequest.class))).thenReturn(
                ReportResponse.builder()
                        .id("rpt-100")
                        .totalScore(9.0)
                        .maxScore(10.0)
                        .build()
        );

        assertDoesNotThrow(() -> consumer.onGradingCompleted(event));

        ArgumentCaptor<CreateReportRequest> captor = ArgumentCaptor.forClass(CreateReportRequest.class);
        verify(reportService).create(captor.capture());

        CreateReportRequest req = captor.getValue();
        assertEquals("sess-100", req.getSessionId());
        assertEquals(123L, req.getUserId());
        assertEquals("Microservices", req.getTopic());
        assertEquals(1, req.getQuestionScores().size());
        assertEquals("q-1", req.getQuestionScores().get(0).getQuestionId());
        assertEquals(9.0, req.getQuestionScores().get(0).getScore());
    }

    @Test
    @DisplayName("onGradingCompleted - when service throws exception, consumer catches and logs without rethrowing")
    void onGradingCompleted_exceptionCaught() {
        GradingCompletedEvent event = GradingCompletedEvent.builder()
                .sessionId("sess-fail")
                .userId("invalid-user-id")
                .build();

        // Should not throw exception (consumer handles gracefully)
        assertDoesNotThrow(() -> consumer.onGradingCompleted(event));
    }
}
