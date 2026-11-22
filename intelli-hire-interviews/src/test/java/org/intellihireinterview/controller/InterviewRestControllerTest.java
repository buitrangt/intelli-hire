package org.intellihireinterview.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.intellihireinterview.dto.CreateSessionRequest;
import org.intellihireinterview.dto.SessionDetailResponse;
import org.intellihireinterview.dto.SessionResponse;
import org.intellihireinterview.entity.InterviewSession;
import org.intellihireinterview.entity.enums.SessionStatus;
import org.intellihireinterview.exception.GlobalExceptionHandler;
import org.intellihireinterview.exception.QuestionGenerationException;
import org.intellihireinterview.exception.SessionNotFoundException;
import org.intellihireinterview.mapper.SessionMapper;
import org.intellihireinterview.service.AnswerService;
import org.intellihireinterview.service.InterviewSessionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import org.springframework.data.domain.PageImpl;

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(InterviewRestController.class)
@Import(GlobalExceptionHandler.class)
class InterviewRestControllerTest {

    @Autowired MockMvc mockMvc;
    @MockBean InterviewSessionService sessionService;
    @MockBean AnswerService answerService;
    @MockBean SessionMapper sessionMapper;

    ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @Test
    void createSession_returns201() throws Exception {
        var session = InterviewSession.builder()
            .id(1L).userId("42").topic("Java").status(SessionStatus.ACTIVE).build();
        var response = new SessionResponse();
        response.setId(1L);
        response.setTopic("Java");
        response.setStatus("ACTIVE");

        when(sessionService.createSession(eq("42"), any())).thenReturn(session);
        when(sessionMapper.toResponse(session)).thenReturn(response);

        var request = new CreateSessionRequest();
        request.setTopic("Java");
        request.setDifficulty("mid");

        mockMvc.perform(post("/api/v1/interviews/sessions")
                .header("X-User-Id", "42")
                .requestAttr("userId", "42")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.topic").value("Java"))
            .andExpect(jsonPath("$.data.status").value("ACTIVE"))
            .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void listSessions_returns200WithPaginatedResult() throws Exception {
        when(sessionService.listSessions(eq("42"), any())).thenReturn(new PageImpl<>(List.of()));

        mockMvc.perform(get("/api/v1/interviews/sessions")
                .header("X-User-Id", "42")
                .requestAttr("userId", "42"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.content").isArray())
            .andExpect(jsonPath("$.data.total_elements").exists())
            .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void createSession_withBlankTopic_returns400() throws Exception {
        var request = new CreateSessionRequest();
        request.setTopic("");

        mockMvc.perform(post("/api/v1/interviews/sessions")
                .header("X-User-Id", "42")
                .requestAttr("userId", "42")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());
    }

    @Test
    void getSession_whenNotFound_returns404() throws Exception {
        when(sessionService.getSessionDetail(99L, "42")).thenThrow(new SessionNotFoundException(99L));

        mockMvc.perform(get("/api/v1/interviews/sessions/99")
                .header("X-User-Id", "42")
                .requestAttr("userId", "42"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.success").value(false))
            .andExpect(jsonPath("$.error_code").value("INT_001"));
    }

    @Test
    void endSession_returns204() throws Exception {
        doNothing().when(sessionService).endSession(1L, "42");

        mockMvc.perform(put("/api/v1/interviews/sessions/1/end")
                .header("X-User-Id", "42")
                .requestAttr("userId", "42"))
            .andExpect(status().isOk());
    }

    @Test
    void createSession_resumeSourceWithoutResumeId_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/interviews/sessions")
                .header("X-User-Id", "42")
                .requestAttr("userId", "42")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"topic\":\"My CV\",\"question_source\":\"resume\",\"question_count\":5}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.success").value(false));
        verify(sessionService, never()).createSession(any(), any());
    }

    @Test
    void createSession_generationFailure_returns502WithMessage() throws Exception {
        when(sessionService.createSession(eq("42"), any()))
            .thenThrow(new QuestionGenerationException("Resume not found"));

        mockMvc.perform(post("/api/v1/interviews/sessions")
                .header("X-User-Id", "42")
                .requestAttr("userId", "42")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"topic\":\"My CV\",\"question_source\":\"resume\",\"resume_id\":\"r1\"}"))
            .andExpect(status().isBadGateway())
            .andExpect(jsonPath("$.errors[0].message").value("Resume not found"));
    }
}
