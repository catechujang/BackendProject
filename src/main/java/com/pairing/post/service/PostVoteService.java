package com.pairing.post.service;

import com.pairing.global.exception.BusinessException;
import com.pairing.global.exception.ErrorCode;
import com.pairing.global.security.LoginUser;
import com.pairing.post.domain.Post;
import com.pairing.post.domain.PostVote;
import com.pairing.post.domain.VoteType;
import com.pairing.post.dto.VoteResponse;
import com.pairing.post.repository.PostRepository;
import com.pairing.post.repository.PostVoteRepository;
import com.pairing.user.domain.User;
import com.pairing.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 게시 글 추천 / 비추천
 *  - 회원 1명은 글 하나에 추천·비추천 중 1번만 (변경·취소 불가)
 *  - 본인 글에는 추천·비추천 불가
 *  - 추천 수가 Post.BEST_THRESHOLD 이상이 되면 개념글 자동 등록
 */
@Service
@RequiredArgsConstructor
public class PostVoteService {

    private final PostRepository postRepository;
    private final PostVoteRepository postVoteRepository;
    private final UserRepository userRepository;

    @Transactional
    public VoteResponse vote(Long postId, VoteType type, LoginUser loginUser) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));
        if (post.isWrittenBy(loginUser.userId())) {
            throw new BusinessException(ErrorCode.SELF_VOTE);
        }
        if (postVoteRepository.existsByPostIdAndUserId(postId, loginUser.userId())) {
            throw new BusinessException(ErrorCode.ALREADY_VOTED);
        }
        User user = userRepository.findById(loginUser.userId())
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));

        try {
            // 동시에 두 번 눌러 exists 확인을 함께 통과해도 DB 유니크 제약(post_id, user_id)에서 막힘
            postVoteRepository.saveAndFlush(new PostVote(post, user, type));
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException(ErrorCode.ALREADY_VOTED);
        }

        boolean becameBest = false;
        if (type == VoteType.UP) {
            postRepository.increaseUpCount(postId);
            becameBest = postRepository.markBestIfReached(postId, Post.BEST_THRESHOLD) == 1;
        } else {
            postRepository.increaseDownCount(postId);
        }

        Post updated = postRepository.findById(postId)
                .orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));
        return VoteResponse.of(updated, type, becameBest);
    }
}
