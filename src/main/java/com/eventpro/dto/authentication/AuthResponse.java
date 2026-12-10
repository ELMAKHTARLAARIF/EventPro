package com.eventpro.dto.authentication;

import com.eventpro.enums.Role;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long accessTokenExpiresIn,   // seconds
        long refreshTokenExpiresIn,  // seconds
        UserInfo user
) {
    /** Public user data only: no password, no secrets. */
    public record UserInfo(Long id, String email, Role role) {
    }
}