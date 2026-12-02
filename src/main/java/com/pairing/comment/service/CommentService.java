package com.pairing.comment.service;

import com.pairing.comment.domain.Comment;
import com.pairing.comment.dto.CommentCreateRequest;
import com.pairing.comment.dto.CommentResponse;
import com.pairing.comment.repository.CommentRepository;
import com.pairing.global.exception.BusinessException;
import com.pairing.global.exception.ErrorCode;
import com.pairing.global.security.LoginUser;
import com.pairing.post.domain.Post;
import com.pairing.post.repository.PostRepository;
import com.pairing.user.domain.Role;
import com.pairing.user.domain.User;
import com.pairing.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 댓글
 *  - 목록 : 누구나 (오래된 순)
 *  - 작성 : 회원만
 *  - 삭제 : 본인 또는 관리자
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CommentService {

    private final CommentRepository commentRepository;
    private final PostRepository postRepository;
    private final UserRepository userRepository;

    public List<CommentResponse> getComments(Long postId, LoginUser loginUser) {
        if (!postRepository.existsById(postId)) {
            throw new BusinessException(ErrorCode.POST_NOT_FOUND);
        }
        Long viewerId = loginUser == null ? null : loginUser.userId();
        return commentRepository.findByPostIdOrderByIdAsc(postId).stream()
                .map(comment -> CommentResponse.of(comment, viewerId))
                .toList();
    }

    @Transactional
    public CommentResponse create(Long postId, CommentCreateRequest req, LoginUser loginUser) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));
        User user = userRepository.findById(loginUser.userId())
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));

        Comment comment = commentRepository.save(new Comment(post, user, req.content().strip()));
        return CommentResponse.of(comment, user.getId());
    }

    @Transactional
    public void delete(Long commentId, LoginUser loginUser) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.COMMENT_NOT_FOUND));
        boolean admin = loginUser.role() == Role.ADMIN;
        if (!admin && !comment.isWrittenBy(loginUser.userId())) {
            throw new BusinessException(ErrorCode.NOT_COMMENT_WRITER);
        }
        commentRepository.delete(comment);
    }
}
