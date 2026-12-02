package com.pairing.admin.service;

import com.pairing.global.exception.BusinessException;
import com.pairing.global.exception.ErrorCode;
import com.pairing.pairing.repository.PairingLikeRepository;
import com.pairing.pairing.repository.PairingRepository;
import com.pairing.post.domain.Post;
import com.pairing.post.repository.PostRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 관리자 - 게시판·조합 관리 */
@Service
@RequiredArgsConstructor
public class AdminContentService {

    private final PostRepository postRepository;
    private final PairingRepository pairingRepository;
    private final PairingLikeRepository pairingLikeRepository;

    /** 개념글 직접 등록 / 해제 (DECISIONS B6) */
    @Transactional
    public boolean changeBest(Long postId, boolean best) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));
        if (best) {
            post.markBest();
        } else {
            post.unmarkBest();
        }
        return post.isBest();
    }

    /** 잘못된 조합 삭제 (좋아요 기록도 함께 삭제 - DECISIONS M4) */
    @Transactional
    public void deletePairing(Long pairingId) {
        if (!pairingRepository.existsById(pairingId)) {
            throw new BusinessException(ErrorCode.PAIRING_NOT_FOUND);
        }
        pairingLikeRepository.deleteAllByPairingId(pairingId);
        pairingRepository.deleteById(pairingId);
    }
}
