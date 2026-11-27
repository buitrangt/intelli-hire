package org.intellihire.authservice.auth.adapter.web.dto;

import java.time.LocalDateTime;

public record SessionResponseDTO(Long id, String deviceInfo, String ipAddress,
                                 LocalDateTime createdAt, LocalDateTime expiresAt, boolean current) {
}
