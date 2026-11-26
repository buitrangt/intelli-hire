package org.intellihire.authservice.oauth.adapter.web.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OAuthCallbackRequestDTO {

    @NotBlank(message = "Mã ủy quyền là bắt buộc")
    private String code;

    @NotBlank(message = "State là bắt buộc")
    private String state;

    @NotBlank(message = "Mã xác nhận phiên OAuth là bắt buộc")
    private String verifier;
}
