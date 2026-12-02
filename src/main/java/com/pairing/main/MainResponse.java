package com.pairing.main;

import com.pairing.pairing.dto.RankingResponse;
import com.pairing.post.dto.PostListResponse;

import java.util.List;

/**
 * 메인 화면에 필요한 데이터를 한 번에
 *
 * @param topPairings    인기 조합 (전체 기간)
 * @param weeklyPairings 이번 주 인기 조합 (최근 7일 좋아요)
 * @param bestPosts      최신 개념글
 * @param recentPosts    최신 게시 글
 */
public record MainResponse(
        List<RankingResponse> topPairings,
        List<RankingResponse> weeklyPairings,
        List<PostListResponse> bestPosts,
        List<PostListResponse> recentPosts
) {
}
