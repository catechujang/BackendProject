package com.pairing.pairing.dto;

import com.pairing.pairing.domain.Pairing;
import com.pairing.pairing.domain.PairingSource;

/**
 * 술-안주 조합 한 건
 *
 * @param source AI (AI 추천) / USER (회원 게시 글 태그로 등록)
 * @param liked  로그인한 회원이 좋아요했는지 (비회원은 항상 false)
 */
public record PairingResponse(
        Long pairingId,
        String drinkName,
        String drinkCategory,
        String foodName,
        String foodCategory,
        PairingSource source,
        String reason,
        int likeCount,
        boolean liked
) {
    public static PairingResponse of(Pairing p, boolean liked) {
        return new PairingResponse(
                p.getId(),
                p.getDrink().getName(),
                p.getDrink().getCategory(),
                p.getFood().getName(),
                p.getFood().getCategory(),
                p.getSource(),
                p.getReason(),
                p.getLikeCount(),
                liked);
    }
}
