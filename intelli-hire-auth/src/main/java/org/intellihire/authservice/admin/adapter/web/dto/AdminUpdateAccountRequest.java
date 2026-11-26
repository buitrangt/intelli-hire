package org.intellihire.authservice.admin.adapter.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AdminUpdateAccountRequest(
        @NotBlank @Email @Size(max = 100) String email,
        @NotBlank @Size(min = 3, max = 50) String username
) {}
