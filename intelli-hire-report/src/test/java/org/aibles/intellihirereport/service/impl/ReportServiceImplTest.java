package org.aibles.intellihirereport.service.impl;

import org.aibles.intellihirereport.dto.*;
import org.aibles.intellihirereport.entity.InterviewReport;
import org.aibles.intellihirereport.entity.QuestionScore;
import org.aibles.intellihirereport.entity.SkillScore;
import org.aibles.intellihirereport.entity.enums.ReportStatus;
import org.aibles.intellihirereport.exception.BadRequestException;
import org.aibles.intellihirereport.exception.DuplicateException;
import org.aibles.intellihirereport.exception.NotFoundException;
import org.aibles.intellihirereport.mapper.ReportMapper;
import org.aibles.intellihirereport.repository.InterviewReportRepository;
import org.aibles.intellihirereport.repository.QuestionScoreRepository;
import org.aibles.intellihirereport.repository.SkillScoreRepository;
import org.aibles.intellihirereport.service.UserProgressService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReportServiceImplTest {

    @Mock
    private InterviewReportRepository reportRepository;

    @Mock
    private SkillScoreRepository skillScoreRepository;

    @Mock
    private QuestionScoreRepository questionScoreRepository;

    @Mock
    private UserProgressService userProgressService;

    @Mock
    private ReportMapper reportMapper;

    @InjectMocks
    private ReportServiceImpl reportService;

    private CreateReportRequest createRequest;
    private InterviewReport reportEntity;
    private ReportResponse reportResponse;

    @BeforeEach
    void setUp() {
        createRequest = CreateReportRequest.builder()
                .sessionId("session-123")
                .userId(1L)
                .topic("Java Core")
                .summary("Overall good performance")
                .questionScores(List.of(
                        QuestionScoreRequest.builder()
                                .questionId("q1")
                                .questionText("What is JVM?")
                                .answerText("Java Virtual Machine")
                                .score(8.0)
                                .maxScore(10.0)
                                .skillName("Java")
                                .build()
                ))
                .build();

        reportEntity = InterviewReport.builder()
                .sessionId("session-123")
                .userId(1L)
                .topic("Java Core")
                .status(ReportStatus.COMPLETED)
                .totalQuestions(1)
                .build();
        reportEntity.setId("rpt-001");

        reportResponse = ReportResponse.builder()
                .id("rpt-001")
                .sessionId("session-123")
                .userId(1L)
                .totalScore(8.0)
                .maxScore(10.0)
                .build();
    }

    @Test
    @DisplayName("create - should throw DuplicateException if sessionId already exists")
    void create_duplicateSessionId_shouldThrowException() {
        when(reportRepository.existsBySessionId("session-123")).thenReturn(true);

        assertThrows(DuplicateException.class, () -> reportService.create(createRequest));
        verify(reportRepository, never()).save(any());
    }

    @Test
    @DisplayName("create - successfully creates report and updates user progress")
    void create_success() {
        when(reportRepository.existsBySessionId("session-123")).thenReturn(false);
        when(reportMapper.toEntity(createRequest)).thenReturn(reportEntity);
        when(reportRepository.save(any(InterviewReport.class))).thenReturn(reportEntity);

        QuestionScore questionScore = QuestionScore.builder()
                .reportId("rpt-001")
                .questionId("q1")
                .score(8.0)
                .maxScore(10.0)
                .skillName("Java")
                .build();
        when(reportMapper.toQuestionScoreEntity(any(), eq("rpt-001"))).thenReturn(questionScore);
        when(questionScoreRepository.saveAll(anyList())).thenReturn(List.of(questionScore));

        SkillScore skillScore = SkillScore.builder()
                .reportId("rpt-001")
                .skillName("Java")
                .score(8.0)
                .maxScore(10.0)
                .questionCount(1)
                .build();
        when(skillScoreRepository.saveAll(anyList())).thenReturn(List.of(skillScore));
        when(reportMapper.toReportResponse(any(), anyList(), anyList())).thenReturn(reportResponse);

        ReportResponse result = reportService.create(createRequest);

        assertNotNull(result);
        assertEquals("rpt-001", result.getId());
        verify(userProgressService).updateProgress(1L, "Java", 8.0);
        verify(reportRepository, times(2)).save(any(InterviewReport.class));
    }

    @Test
    @DisplayName("getBySessionId - should throw NotFoundException when not found")
    void getBySessionId_notFound_shouldThrowException() {
        when(reportRepository.findBySessionId("unknown")).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> reportService.getBySessionId("unknown"));
    }

    @Test
    @DisplayName("getBySessionId - success")
    void getBySessionId_success() {
        when(reportRepository.findBySessionId("session-123")).thenReturn(Optional.of(reportEntity));
        when(skillScoreRepository.findByReportId("rpt-001")).thenReturn(Collections.emptyList());
        when(questionScoreRepository.findByReportId("rpt-001")).thenReturn(Collections.emptyList());
        when(reportMapper.toReportResponse(eq(reportEntity), anyList(), anyList())).thenReturn(reportResponse);

        ReportResponse result = reportService.getBySessionId("session-123");

        assertNotNull(result);
        assertEquals("session-123", result.getSessionId());
    }

    @Test
    @DisplayName("getById - should throw NotFoundException when not found")
    void getById_notFound_shouldThrowException() {
        when(reportRepository.findById("unknown")).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> reportService.getById("unknown"));
    }

    @Test
    @DisplayName("getById - success")
    void getById_success() {
        when(reportRepository.findById("rpt-001")).thenReturn(Optional.of(reportEntity));
        when(skillScoreRepository.findByReportId("rpt-001")).thenReturn(Collections.emptyList());
        when(questionScoreRepository.findByReportId("rpt-001")).thenReturn(Collections.emptyList());
        when(reportMapper.toReportResponse(eq(reportEntity), anyList(), anyList())).thenReturn(reportResponse);

        ReportResponse result = reportService.getById("rpt-001");

        assertNotNull(result);
        assertEquals("rpt-001", result.getId());
    }

    @Test
    @DisplayName("getHistoryByUserId - with valid status")
    void getHistoryByUserId_withStatus() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<InterviewReport> page = new PageImpl<>(List.of(reportEntity), pageable, 1);
        when(reportRepository.findByUserIdAndStatus(1L, ReportStatus.COMPLETED, pageable)).thenReturn(page);
        when(reportMapper.toReportSummaryResponse(any())).thenReturn(ReportSummaryResponse.builder().id("rpt-001").build());

        PageResponse<ReportSummaryResponse> result = reportService.getHistoryByUserId(1L, "COMPLETED", pageable);

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
    }

    @Test
    @DisplayName("getHistoryByUserId - with invalid status throws BadRequestException")
    void getHistoryByUserId_invalidStatus_shouldThrowException() {
        Pageable pageable = PageRequest.of(0, 10);
        assertThrows(BadRequestException.class, () -> reportService.getHistoryByUserId(1L, "INVALID_STATUS", pageable));
    }

    @Test
    @DisplayName("getHistoryByUserId - without status")
    void getHistoryByUserId_withoutStatus() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<InterviewReport> page = new PageImpl<>(List.of(reportEntity), pageable, 1);
        when(reportRepository.findByUserId(1L, pageable)).thenReturn(page);
        when(reportMapper.toReportSummaryResponse(any())).thenReturn(ReportSummaryResponse.builder().id("rpt-001").build());

        PageResponse<ReportSummaryResponse> result = reportService.getHistoryByUserId(1L, null, pageable);

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
    }

    @Test
    @DisplayName("update - success")
    void update_success() {
        UpdateReportRequest updateRequest = UpdateReportRequest.builder()
                .summary("New summary")
                .roadmapJson(Map.of("step", 1))
                .build();
        when(reportRepository.findById("rpt-001")).thenReturn(Optional.of(reportEntity));
        when(reportMapper.toJsonString(any())).thenReturn("{\"step\":1}");
        when(reportRepository.save(any(InterviewReport.class))).thenReturn(reportEntity);
        when(reportMapper.toReportResponse(eq(reportEntity), any(), any())).thenReturn(reportResponse);

        ReportResponse result = reportService.update("rpt-001", updateRequest);

        assertNotNull(result);
        verify(reportRepository).save(reportEntity);
    }

    @Test
    @DisplayName("getStatsByUserId - calculate top and weak skills correctly")
    void getStatsByUserId_success() {
        when(reportRepository.countByUserId(1L)).thenReturn(5);
        when(reportRepository.getAverageScorePercentByUserId(1L)).thenReturn(85.5);
        when(reportRepository.getMaxScorePercentByUserId(1L)).thenReturn(95.0);
        when(reportRepository.getMinScorePercentByUserId(1L)).thenReturn(70.0);

        UserProgressResponse p1 = UserProgressResponse.builder().skillName("Java").averageScore(90.0).totalAttempts(3).build();
        UserProgressResponse p2 = UserProgressResponse.builder().skillName("Spring").averageScore(80.0).totalAttempts(2).build();
        UserProgressResponse p3 = UserProgressResponse.builder().skillName("SQL").averageScore(75.0).totalAttempts(1).build();
        when(userProgressService.getByUserId(1L)).thenReturn(List.of(p1, p2, p3));

        UserStatsResponse stats = reportService.getStatsByUserId(1L);

        assertNotNull(stats);
        assertEquals(5, stats.getTotalSessions());
        assertEquals(85.5, stats.getAverageScore());
        assertEquals(95.0, stats.getHighestScore());
        assertEquals(70.0, stats.getLowestScore());
        assertEquals(3, stats.getTopSkills().size());
        assertEquals("Java", stats.getTopSkills().get(0).getSkillName());
        assertEquals("SQL", stats.getWeakSkills().get(0).getSkillName());
    }

    @Test
    @DisplayName("regenerateRoadmap - success")
    void regenerateRoadmap_success() {
        when(reportRepository.findById("rpt-001")).thenReturn(Optional.of(reportEntity));
        when(reportMapper.toJsonString(any())).thenReturn("{\"new\":true}");
        when(reportRepository.save(any())).thenReturn(reportEntity);
        when(reportMapper.toReportResponse(eq(reportEntity), any(), any())).thenReturn(reportResponse);

        ReportResponse result = reportService.regenerateRoadmap("rpt-001", Map.of("new", true));

        assertNotNull(result);
        verify(reportRepository).save(reportEntity);
    }

    @Test
    @DisplayName("deleteBySessionId - success")
    void deleteBySessionId_success() {
        when(reportRepository.findBySessionId("session-123")).thenReturn(Optional.of(reportEntity));

        reportService.deleteBySessionId("session-123");

        verify(reportRepository).delete(reportEntity);
    }

    @Test
    @DisplayName("getAllReports - success")
    void getAllReports_success() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<InterviewReport> page = new PageImpl<>(List.of(reportEntity), pageable, 1);
        when(reportRepository.findAll(pageable)).thenReturn(page);
        when(reportMapper.toReportSummaryResponse(any())).thenReturn(ReportSummaryResponse.builder().id("rpt-001").build());

        PageResponse<ReportSummaryResponse> result = reportService.getAllReports(pageable);

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
    }
}
