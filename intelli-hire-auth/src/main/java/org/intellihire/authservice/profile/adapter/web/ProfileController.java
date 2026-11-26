package org.intellihire.authservice.profile.adapter.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.intellihire.authservice.profile.adapter.web.dto.ProfileResponseDTO;
import org.intellihire.authservice.profile.adapter.web.dto.UpdateProfileRequestDTO;
import org.intellihire.authservice.profile.domain.UserProfileEntity;
import org.intellihire.authservice.profile.usecase.GetProfileUseCase;
import org.intellihire.authservice.profile.usecase.ProfileAvatarService;
import org.intellihire.authservice.shared.exception.BaseException;
import org.intellihire.authservice.shared.exception.ErrorCode;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;

import org.intellihire.authservice.profile.usecase.UpdateProfileUseCase;
import org.intellihire.authservice.shared.config.JwtAuthenticationToken;
import org.intellihire.authservice.shared.dto.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

@Slf4j
@RestController
@RequestMapping("/v1/profiles")
@RequiredArgsConstructor
@Tag(name = "User Profile", description = "User profile management endpoints")
@SecurityRequirement(name = "bearerAuth")
public class ProfileController {

    private final GetProfileUseCase getProfileUseCase;
    private final UpdateProfileUseCase updateProfileUseCase;
    private final ProfileAvatarService avatarService;

    @PostMapping(path = "/me/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("@accountAuthorizationRepository.hasPermission(principal.accountId, 'profiles:update:self')")
    public ResponseEntity<ApiResponse<Void>> uploadAvatar(
            @AuthenticationPrincipal JwtAuthenticationToken authentication,
            @RequestPart("file") MultipartFile file
    ) {
        try (var input = file.getInputStream()) {
            avatarService.upload(authentication.getAccountId(), input, file.getSize());
        } catch (IOException e) {
            throw new BaseException(ErrorCode.AVATAR_INVALID_IMAGE, e);
        }
        return ResponseEntity.ok(ApiResponse.success("Đã cập nhật ảnh đại diện."));
    }

    @GetMapping(value = "/me/avatar", produces = MediaType.IMAGE_PNG_VALUE)
    @PreAuthorize("@accountAuthorizationRepository.hasPermission(principal.accountId, 'profiles:read:self')")
    public ResponseEntity<byte[]> getAvatar(@AuthenticationPrincipal JwtAuthenticationToken authentication) {
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).cacheControl(CacheControl.noStore())
                .body(avatarService.get(authentication.getAccountId()));
    }

    @GetMapping("/me")
    @PreAuthorize("@accountAuthorizationRepository.hasPermission(principal.accountId, 'profiles:read:self')")
    @Operation(summary = "Get current user profile", description = "Retrieves the profile of the authenticated user")
    public ResponseEntity<ApiResponse<ProfileResponseDTO>> getMyProfile(
            @AuthenticationPrincipal JwtAuthenticationToken authentication
    ) {
        log.debug("Get profile request for account: {}", authentication.getAccountId());
        UserProfileEntity profile = getProfileUseCase.execute(authentication.getAccountId());
        return ResponseEntity.ok(ApiResponse.success(ProfileResponseDTO.fromEntity(profile)));
    }

    @PutMapping("/me")
    @PreAuthorize("@accountAuthorizationRepository.hasPermission(principal.accountId, 'profiles:update:self')")
    @Operation(summary = "Update current user profile", description = "Updates profile details for the authenticated user")
    public ResponseEntity<ApiResponse<ProfileResponseDTO>> updateMyProfile(
            @AuthenticationPrincipal JwtAuthenticationToken authentication,
            @Valid @RequestBody UpdateProfileRequestDTO request
    ) {
        log.info("Update profile request for account: {}", authentication.getAccountId());
        UserProfileEntity updatedProfile = updateProfileUseCase.execute(request.toCommand(authentication.getAccountId()));
        return ResponseEntity.ok(ApiResponse.success("Hồ sơ đã được cập nhật thành công", ProfileResponseDTO.fromEntity(updatedProfile)));
    }
}
