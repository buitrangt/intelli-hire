package org.intellihirereport.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.intellihirereport.dto.*;
import org.intellihirereport.exception.ErrorCode;
import org.intellihirereport.exception.ForbiddenException;
import org.intellihirereport.exception.NotFoundException;
import org.intellihirereport.service.ReportService;
import org.intellihirereport.service.UserProgressService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ReportControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ReportService reportService;

    @MockitoBean
    private UserProgressService userProgressService;

    @Test
    @DisplayName("POST /v1/reports - should return 201 Created on valid request")
    void createReport_success() throws Exception {
        CreateReportRequest request = CreateReportRequest.builder()
                .sessionId("sess-1")
                .userId(1L)
                .questionScores(List.of(
                        QuestionScoreRequest.builder()
                                .questionId("q1")
                                .score(8.0)
                                .maxScore(10.0)
                                .build()
                ))
                .build();

        ReportResponse response = ReportResponse.builder()
                .id("rpt-1")
                .sessionId("sess-1")
                .userId(1L)
                .totalScore(8.0)
                .maxScore(10.0)
                .build();

        when(reportService.create(any(CreateReportRequest.class))).thenReturn(response);

        mockMvc.perform(post("/v1/reports")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value("rpt-1"));
    }

    @Test
    @DisplayName("GET /v1/reports/session/{sessionId} - returns report")
    void getBySessionId_success() throws Exception {
        ReportResponse response = ReportResponse.builder()
                .id("rpt-1")
                .sessionId("sess-1")
                .build();

        when(reportService.getBySessionId("sess-1")).thenReturn(response);

        mockMvc.perform(get("/v1/reports/session/{sessionId}", "sess-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.session_id").value("sess-1"));
    }

    @Test
    @DisplayName("GET /v1/reports/session/{sessionId} - 404 when not found")
    void getBySessionId_notFound() throws Exception {
        when(reportService.getBySessionId("sess-unknown")).thenThrow(new NotFoundException(ErrorCode.RPT_001));

        mockMvc.perform(get("/v1/reports/session/{sessionId}", "sess-unknown"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error_code").value("RPT_001"));
    }

    @Test
    @DisplayName("GET /v1/reports/{id} - returns report")
    void getById_success() throws Exception {
        ReportResponse response = ReportResponse.builder()
                .id("rpt-1")
                .build();

        when(reportService.getById("rpt-1")).thenReturn(response);

        mockMvc.perform(get("/v1/reports/{id}", "rpt-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value("rpt-1"));
    }

    @Test
    @DisplayName("PUT /v1/reports/{id} - updates report")
    void updateReport_success() throws Exception {
        UpdateReportRequest req = UpdateReportRequest.builder().summary("Updated").build();
        ReportResponse response = ReportResponse.builder().id("rpt-1").summary("Updated").build();

        when(reportService.update(eq("rpt-1"), any(UpdateReportRequest.class))).thenReturn(response);

        mockMvc.perform(put("/v1/reports/{id}", "rpt-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.summary").value("Updated"));
    }

    @Test
    @DisplayName("DELETE /v1/reports/session/{sessionId} - deletes report")
    void deleteBySessionId_success() throws Exception {
        doNothing().when(reportService).deleteBySessionId("sess-1");

        mockMvc.perform(delete("/v1/reports/session/{sessionId}", "sess-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    @DisplayName("GET /v1/reports/history/{userId} - returns history")
    void getHistory_success() throws Exception {
        PageResponse<ReportSummaryResponse> page = PageResponse.<ReportSummaryResponse>builder()
                .content(List.of(ReportSummaryResponse.builder().id("rpt-1").build()))
                .page(0)
                .size(10)
                .totalElements(1)
                .totalPages(1)
                .build();

        when(reportService.getHistoryByUserId(eq(1L), any(), any(Pageable.class))).thenReturn(page);

        mockMvc.perform(get("/v1/reports/history/{userId}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].id").value("rpt-1"));
    }

    @Test
    @DisplayName("GET /v1/reports/stats/{userId} - returns user stats")
    void getStats_success() throws Exception {
        UserStatsResponse stats = UserStatsResponse.builder()
                .userId(1L)
                .totalSessions(3)
                .averageScore(85.0)
                .build();

        when(reportService.getStatsByUserId(1L)).thenReturn(stats);

        mockMvc.perform(get("/v1/reports/stats/{userId}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total_sessions").value(3))
                .andExpect(jsonPath("$.data.average_score").value(85.0));
    }

    @Test
    @DisplayName("GET /v1/reports/progress/{userId} - returns user progress")
    void getProgress_success() throws Exception {
        UserProgressResponse prog = UserProgressResponse.builder()
                .userId(1L)
                .skillName("Java")
                .latestScore(8.0)
                .build();

        when(userProgressService.getByUserId(1L)).thenReturn(List.of(prog));

        mockMvc.perform(get("/v1/reports/progress/{userId}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].skill_name").value("Java"));
    }

    @Test
    @DisplayName("GET /v1/reports/progress/{userId}/{skillName} - returns skill progress")
    void getProgressBySkill_success() throws Exception {
        UserProgressResponse prog = UserProgressResponse.builder()
                .userId(1L)
                .skillName("Java")
                .latestScore(8.0)
                .build();

        when(userProgressService.getByUserIdAndSkillName(1L, "Java")).thenReturn(prog);

        mockMvc.perform(get("/v1/reports/progress/{userId}/{skillName}", 1L, "Java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.skill_name").value("Java"));
    }

    @Test
    @DisplayName("POST /v1/reports/{id}/regenerate - regenerates roadmap")
    void regenerateRoadmap_success() throws Exception {
        RegenerateRoadmapRequest req = RegenerateRoadmapRequest.builder()
                .roadmapJson(Map.of("focus", "Algorithms"))
                .build();

        ReportResponse response = ReportResponse.builder()
                .id("rpt-1")
                .roadmapJson(Map.of("focus", "Algorithms"))
                .build();

        when(reportService.regenerateRoadmap(eq("rpt-1"), any())).thenReturn(response);

        mockMvc.perform(post("/v1/reports/{id}/regenerate", "rpt-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roadmap_json.focus").value("Algorithms"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"USER", "USER,NOT_ADMIN", "SUPER_ADMIN_ASSISTANT", "ROLE_ADMIN"})
    @DisplayName("GET /v1/reports/admin/all - forbidden when not admin")
    void getAllReports_forbidden(String roles) throws Exception {
        mockMvc.perform(get("/v1/reports/admin/all")
                        .header("X-User-Role", roles))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error_code").value("RPT_005"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "SUPER_ADMIN", "USER, SUPER_ADMIN", "USER,ADMIN"})
    @DisplayName("GET /v1/reports/admin/all - success when admin role provided")
    void getAllReports_adminSuccess(String roles) throws Exception {
        PageResponse<ReportSummaryResponse> page = PageResponse.<ReportSummaryResponse>builder()
                .content(List.of(ReportSummaryResponse.builder().id("rpt-admin").build()))
                .page(0)
                .size(10)
                .totalElements(1)
                .totalPages(1)
                .build();

        when(reportService.getAllReports(any(Pageable.class))).thenReturn(page);

        mockMvc.perform(get("/v1/reports/admin/all")
                        .header("X-User-Role", roles))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].id").value("rpt-admin"));
    }

    @Test
    void getAdminReport_requiresAdministrator() throws Exception {
        when(reportService.getById("rpt-admin")).thenReturn(ReportResponse.builder().id("rpt-admin").build());
        mockMvc.perform(get("/v1/reports/admin/rpt-admin").header("X-User-Role", "USER,SUPER_ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value("rpt-admin"));
        mockMvc.perform(get("/v1/reports/admin/rpt-admin").header("X-User-Role", "USER"))
                .andExpect(status().isForbidden());
    }
}
