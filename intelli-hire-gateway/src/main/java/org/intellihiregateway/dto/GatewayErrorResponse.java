package org.aibles.intellihiregateway.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GatewayErrorResponse {

    private String code;
    private String message;
    private int status;
    @Builder.Default
    private Instant timestamp = Instant.now();
}
