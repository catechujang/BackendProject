package com.pairing.admin.dto;

import com.pairing.user.domain.UserStatus;
import jakarta.validation.constraints.NotNull;

/** {"status": "BANNED"} (정지) 또는 {"status": "ACTIVE"} (정지 해제) */
public record StatusChangeRequest(@NotNull UserStatus status) {
}
