package com.pairing.post.dto;

import com.pairing.post.domain.VoteType;
import jakarta.validation.constraints.NotNull;

/** 추천/비추천 요청 { "type": "UP" } 또는 { "type": "DOWN" } */
public record VoteRequest(@NotNull VoteType type) {
}
