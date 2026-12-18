package org.intellihire.authservice.admin.adapter.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record UpdateRolePermissionsRequest(
        @JsonProperty("permission_ids") @NotNull @Size(max = 200)
        Set<@NotNull @Positive Long> permissionIds
) {}
