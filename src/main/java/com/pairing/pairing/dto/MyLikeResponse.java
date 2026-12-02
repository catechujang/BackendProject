package com.pairing.pairing.dto;

import java.time.LocalDateTime;

/** 마이 페이지 - 내가 좋아요한 조합 */
public record MyLikeResponse(LocalDateTime likedAt, PairingResponse pairing) {
}
