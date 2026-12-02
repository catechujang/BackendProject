package com.pairing.post.dto;

import com.pairing.global.util.IpUtils;
import com.pairing.post.domain.Post;
import com.pairing.post.domain.VoteType;

import java.time.LocalDateTime;

/**
 * 게시 글 상세
 *
 * @param guest    비회원 글 여부 → true 면 수정/삭제 시 비밀번호 입력창 표시
 * @param mine     로그인한 회원 본인의 글인지 → true 면 수정/삭제 버튼 표시
 * @param writerIp 비회원 글만 앞 두 자리만 공개 (예: 123.45), 회원 글은 null
 * @param myVote   로그인한 회원이 누른 추천/비추천 (UP / DOWN / 안 눌렀거나 비회원이면 null)
 * @param updatedAt 수정한 적 없으면 null
 */
public record PostDetailResponse(
        Long postId,
        String title,
        String content,
        String writerName,
        boolean guest,
        boolean mine,
        String writerIp,
        String drinkName,
        String foodName,
        int viewCount,
        int upCount,
        int downCount,
        boolean best,
        VoteType myVote,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static PostDetailResponse of(Post post, Long viewerId, VoteType myVote) {
        return new PostDetailResponse(
                post.getId(),
                post.getTitle(),
                post.getContent(),
                writerNameOf(post),
                post.isGuestPost(),
                viewerId != null && post.isWrittenBy(viewerId),
                post.isGuestPost() ? IpUtils.mask(post.getWriterIp()) : null,
                post.getDrinkName(),
                post.getFoodName(),
                post.getViewCount(),
                post.getUpCount(),
                post.getDownCount(),
                post.isBest(),
                myVote,
                post.getCreatedAt(),
                post.getUpdatedAt());
    }

    static String writerNameOf(Post post) {
        return post.isGuestPost() ? post.getGuestName() : post.getUser().getNickname();
    }
}
