package com.pairing.post.dto;

import com.pairing.post.domain.Post;
import com.pairing.post.domain.VoteType;

/**
 * 추천/비추천 후 최신 상태 - 프론트는 이 값으로 화면의 숫자를 갱신
 *
 * @param becameBest 이번 추천으로 개념글이 되었는지 (알림 표시용)
 */
public record VoteResponse(
        VoteType myVote,
        int upCount,
        int downCount,
        boolean best,
        boolean becameBest
) {
    public static VoteResponse of(Post post, VoteType myVote, boolean becameBest) {
        return new VoteResponse(myVote, post.getUpCount(), post.getDownCount(), post.isBest(), becameBest);
    }
}
