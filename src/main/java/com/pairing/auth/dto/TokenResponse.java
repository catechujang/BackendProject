package com.pairing.auth.dto;

public record TokenResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        Long userId,
        String nickname,
        String role
) {
}
