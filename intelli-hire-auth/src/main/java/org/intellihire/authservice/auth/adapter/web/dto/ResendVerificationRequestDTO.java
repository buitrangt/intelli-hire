package org.intellihire.authservice.auth.adapter.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResendVerificationRequestDTO(
        @NotBlank(message = "Email là bắt buộc")
        @Email(message = "Định dạng email không hợp lệ")
        @Size(max = 100, message = "Email không được vượt quá 100 ký tự")
        String email
) {
}
