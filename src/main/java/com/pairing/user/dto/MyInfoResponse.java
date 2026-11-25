package com.pairing.user.dto;

import com.pairing.user.domain.User;

import java.time.LocalDateTime;

public record MyInfoResponse(
        Long userId,
        String loginId,
        String nickname,
        String email,
        String role,
        LocalDateTime createdAt
) {
    public static MyInfoResponse from(User user) {
        return new MyInfoResponse(user.getId(), user.getLoginId(), user.getNickname(),
                user.getEmail(), user.getRole().name(), user.getCreatedAt());
    }
}
