package com.pairing.admin.dto;

import jakarta.validation.constraints.NotNull;

/** {"best": true} 개념글 등록 / {"best": false} 개념글 해제 */
public record BestChangeRequest(@NotNull Boolean best) {
}
