package com.pairing.post.dto;

import com.pairing.post.domain.Post;

import java.time.LocalDateTime;

/** 게시 글 목록의 한 줄 */
public record PostListResponse(
        Long postId,
        String title,
        String writerName,
        boolean guest,
        String drinkName,
        String foodName,
        int viewCount,
        int upCount,
        int downCount,
        long commentCount,
        boolean best,
        LocalDateTime createdAt
) {
    public static PostListResponse of(Post post, long commentCount) {
        return new PostListResponse(
                post.getId(),
                post.getTitle(),
                PostDetailResponse.writerNameOf(post),
                post.isGuestPost(),
                post.getDrinkName(),
                post.getFoodName(),
                post.getViewCount(),
                post.getUpCount(),
                post.getDownCount(),
                commentCount,
                post.isBest(),
                post.getCreatedAt());
    }
}
