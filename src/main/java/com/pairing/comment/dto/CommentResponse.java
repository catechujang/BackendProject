package com.pairing.comment.dto;

import com.pairing.comment.domain.Comment;

import java.time.LocalDateTime;

/**
 * @param mine 로그인한 회원 본인의 댓글인지 → true 면 삭제 버튼 표시
 */
public record CommentResponse(
        Long commentId,
        Long postId,
        String writerName,
        boolean mine,
        String content,
        LocalDateTime createdAt
) {
    public static CommentResponse of(Comment comment, Long viewerId) {
        return new CommentResponse(
                comment.getId(),
                comment.getPost().getId(),
                comment.getUser().getNickname(),
                viewerId != null && comment.isWrittenBy(viewerId),
                comment.getContent(),
                comment.getCreatedAt());
    }
}
