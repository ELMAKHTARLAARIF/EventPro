package com.eventpro.dto.authentication;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Used by both /api/auth/refresh and /api/auth/logout. */
public record RefreshTokenRequest(
        @NotBlank @Size(max = 200) String refreshToken
) {
}