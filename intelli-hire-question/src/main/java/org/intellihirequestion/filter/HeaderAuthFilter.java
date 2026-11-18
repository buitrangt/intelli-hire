package org.aibles.intellihirequestion.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.aibles.intellihirequestion.dto.response.ErrorResponse;
import org.aibles.intellihirequestion.exception.ErrorCode;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * The gateway authenticates the JWT and forwards X-User-Id / X-User-Role / X-User-Name.
 * This filter rejects requests without X-User-Id; it never defaults it.
 * GET /v1/questions/random is open because interview-service calls it service-to-service
 * without user headers (QuestionServiceClient); it only ever returns APPROVED, active questions.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
@RequiredArgsConstructor
public class HeaderAuthFilter extends OncePerRequestFilter {

    static final String RANDOM_PATH = "/v1/questions/random";
    private static final List<String> PUBLIC_PREFIXES = List.of(
            "/health", "/actuator", "/swagger-ui", "/v3/api-docs", "/error");

    private final ObjectMapper objectMapper;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if ("GET".equalsIgnoreCase(request.getMethod()) && path.equals(RANDOM_PATH)) {
            return true;
        }
        return PUBLIC_PREFIXES.stream().anyMatch(path::startsWith);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String userId = request.getHeader(MdcLoggingFilter.USER_ID_HEADER);
        if (userId == null || userId.isBlank()) {
            writeUnauthorized(request, response);
            return;
        }
        chain.doFilter(request, response);
    }

    private void writeUnauthorized(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        ErrorCode code = ErrorCode.COM_002;
        ErrorResponse body = ErrorResponse.builder()
                .success(false)
                .code(code.name())
                .message(code.getMessage())
                .path(request.getRequestURI())
                .timestamp(Instant.now())
                .build();
        response.setStatus(code.getStatus().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), body);
    }
}
