package org.aibles.intellihirereport.mapper;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.aibles.intellihirereport.dto.*;
import org.aibles.intellihirereport.entity.InterviewReport;
import org.aibles.intellihirereport.entity.QuestionScore;
import org.aibles.intellihirereport.entity.SkillScore;
import org.aibles.intellihirereport.entity.UserProgress;
import org.aibles.intellihirereport.entity.enums.ReportStatus;
import org.aibles.intellihirereport.exception.BadRequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;

class ReportMapperTest {

    private ReportMapper reportMapper;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        reportMapper = new ReportMapper(objectMapper);
    }

    @Test
    @DisplayName("toEntity - null request returns null")
    void toEntity_null() {
        assertNull(reportMapper.toEntity(null));
    }

    @Test
    @DisplayName("toEntity - maps all fields")
    void toEntity_success() {
        CreateReportRequest request = CreateReportRequest.builder()
                .sessionId("sess-1")
                .userId(10L)
                .topic("AI")
                .summary("Summary")
                .roadmapJson(Map.of("step", "1"))
                .build();

        InterviewReport entity = reportMapper.toEntity(request);
        assertNotNull(entity);
        assertEquals("sess-1", entity.getSessionId());
        assertEquals(10L, entity.getUserId());
        assertEquals("AI", entity.getTopic());
        assertEquals("Summary", entity.getSummary());
        assertTrue(entity.getRoadmapJson().contains("\"step\":\"1\""));
    }

    @Test
    @DisplayName("toQuestionScoreEntity - success")
    void toQuestionScoreEntity_success() {
        QuestionScoreRequest req = QuestionScoreRequest.builder()
                .questionId("q1")
                .questionText("text")
                .answerText("ans")
                .score(5.0)
                .maxScore(10.0)
                .feedback("ok")
                .skillName("skill")
                .build();

        QuestionScore entity = reportMapper.toQuestionScoreEntity(req, "rpt-1");
        assertNotNull(entity);
        assertEquals("rpt-1", entity.getReportId());
        assertEquals("q1", entity.getQuestionId());
        assertEquals(5.0, entity.getScore());
    }

    @Test
    @DisplayName("toReportResponse - success")
    void toReportResponse_success() {
        InterviewReport report = InterviewReport.builder()
                .sessionId("sess-1")
                .userId(10L)
                .topic("Java")
                .totalScore(8.0)
                .maxScore(10.0)
                .status(ReportStatus.COMPLETED)
                .totalQuestions(1)
                .roadmapJson("{\"test\":true}")
                .build();
        report.setId("rpt-1");

        SkillScore skillScore = SkillScore.builder()
                .skillName("Java")
                .score(8.0)
                .maxScore(10.0)
                .questionCount(1)
                .build();

        QuestionScore questionScore = QuestionScore.builder()
                .questionId("q1")
                .score(8.0)
                .maxScore(10.0)
                .build();

        ReportResponse response = reportMapper.toReportResponse(report, List.of(skillScore), List.of(questionScore));
        assertNotNull(response);
        assertEquals("rpt-1", response.getId());
        assertEquals(1, response.getSkillScores().size());
        assertEquals(1, response.getQuestionScores().size());
    }

    @Test
    @DisplayName("toReportSummaryResponse - success")
    void toReportSummaryResponse_success() {
        InterviewReport report = InterviewReport.builder()
                .sessionId("sess-1")
                .userId(10L)
                .topic("Java")
                .totalScore(8.0)
                .maxScore(10.0)
                .status(ReportStatus.COMPLETED)
                .totalQuestions(1)
                .build();
        report.setId("rpt-1");

        ReportSummaryResponse summary = reportMapper.toReportSummaryResponse(report);
        assertNotNull(summary);
        assertEquals("rpt-1", summary.getId());
        assertEquals("COMPLETED", summary.getStatus());
    }

    @Test
    @DisplayName("toUserProgressResponse - success")
    void toUserProgressResponse_success() {
        UserProgress progress = UserProgress.builder()
                .userId(10L)
                .skillName("Java")
                .latestScore(8.5)
                .averageScore(8.0)
                .totalAttempts(3)
                .scoreTrend(List.of(7.5, 8.0, 8.5))
                .build();
        progress.setId("prg-1");

        UserProgressResponse res = reportMapper.toUserProgressResponse(progress);
        assertNotNull(res);
        assertEquals("prg-1", res.getId());
        assertEquals("Java", res.getSkillName());
        assertEquals(3, res.getTotalAttempts());
        assertEquals(3, res.getScoreTrend().size());
    }

    @Test
    @DisplayName("toJsonString - throws BadRequestException on invalid json serialization")
    void toJsonString_invalidJson() {
        ObjectMapper mockMapper = org.mockito.Mockito.mock(ObjectMapper.class);
        ReportMapper badMapper = new ReportMapper(mockMapper);

        try {
            org.mockito.Mockito.when(mockMapper.writeValueAsString(any())).thenThrow(new JsonProcessingException("Error") {});
        } catch (JsonProcessingException e) {
            fail(e);
        }

        assertThrows(BadRequestException.class, () -> badMapper.toJsonString(new Object()));
    }
}
