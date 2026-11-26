package org.intellihire.authservice.admin.adapter.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.Set;

@Data
public class CreateRoleRequestDTO {

    @NotBlank(message = "Tên vai trò là bắt buộc")
    @Size(max = 50, message = "Tên vai trò không được vượt quá 50 ký tự")
    private String name;

    @Size(max = 255, message = "Mô tả không được vượt quá 255 ký tự")
    private String description;

    @JsonProperty("permission_ids")
    @NotNull
    @Size(max = 200)
    private Set<@NotNull @Positive Long> permissionIds = Set.of();
}
