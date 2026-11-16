package org.aibles.intellihirequestion.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import org.aibles.intellihirequestion.dto.response.BaseResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Health")
@RestController
public class HealthController {

    @Operation(summary = "Liveness check (no auth)")
    @GetMapping("/health")
    public BaseResponse<Map<String, String>> health() {
        return BaseResponse.ok(Map.of("status", "UP", "service", "question-service"));
    }
}
