package com.pairing.admin.dto;

import com.pairing.user.domain.Role;
import jakarta.validation.constraints.NotNull;

/** {"role": "ADMIN"} 또는 {"role": "USER"} */
public record RoleChangeRequest(@NotNull Role role) {
}
