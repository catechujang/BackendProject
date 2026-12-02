package com.pairing.admin.dto;

import com.pairing.user.domain.Role;
import com.pairing.user.domain.User;
import com.pairing.user.domain.UserStatus;

import java.time.LocalDateTime;

public record AdminUserResponse(Long userId, String loginId, String nickname, String email,
                                Role role, UserStatus status, LocalDateTime createdAt) {

    public static AdminUserResponse from(User u) {
        return new AdminUserResponse(u.getId(), u.getLoginId(), u.getNickname(), u.getEmail(),
                u.getRole(), u.getStatus(), u.getCreatedAt());
    }
}
