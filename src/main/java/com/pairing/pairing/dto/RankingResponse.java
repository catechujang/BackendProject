package com.pairing.pairing.dto;

/**
 * 인기 조합 랭킹 한 줄
 *
 * @param rank        순위 (1부터)
 * @param periodLikes 랭킹 기간 동안 받은 좋아요 수 (전체 기간이면 pairing.likeCount 와 같음)
 */
public record RankingResponse(int rank, long periodLikes, PairingResponse pairing) {
}
