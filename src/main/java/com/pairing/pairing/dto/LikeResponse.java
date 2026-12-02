package com.pairing.pairing.dto;

/** 좋아요 / 좋아요 취소 결과 */
public record LikeResponse(Long pairingId, boolean liked, int likeCount) {
}
