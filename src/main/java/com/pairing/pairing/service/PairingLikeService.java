package com.pairing.pairing.service;

import com.pairing.global.common.PageResponse;
import com.pairing.global.exception.BusinessException;
import com.pairing.global.exception.ErrorCode;
import com.pairing.pairing.domain.Pairing;
import com.pairing.pairing.domain.PairingLike;
import com.pairing.pairing.dto.LikeResponse;
import com.pairing.pairing.dto.MyLikeResponse;
import com.pairing.pairing.dto.PairingResponse;
import com.pairing.pairing.repository.PairingLikeRepository;
import com.pairing.pairing.repository.PairingRepository;
import com.pairing.user.domain.User;
import com.pairing.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 조합 좋아요 (회원 1명당 조합 하나에 1번, 취소 가능)
 * pairing.like_count 는 랭킹용 캐시 값이라 좋아요 추가/삭제 시 DB 에서 직접 +1/-1 합니다.
 */
@Service
@RequiredArgsConstructor
public class PairingLikeService {

    private static final int MAX_PAGE_SIZE = 50;

    private final PairingRepository pairingRepository;
    private final PairingLikeRepository pairingLikeRepository;
    private final UserRepository userRepository;

    @Transactional
    public LikeResponse like(Long pairingId, Long userId) {
        Pairing pairing = pairingRepository.findById(pairingId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PAIRING_NOT_FOUND));
        if (pairingLikeRepository.existsByPairingIdAndUserId(pairingId, userId)) {
            throw new BusinessException(ErrorCode.ALREADY_LIKED);
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
        try {
            // 동시에 두 번 눌러도 DB 유니크 제약(pairing_id, user_id)에서 막힘
            pairingLikeRepository.saveAndFlush(new PairingLike(pairing, user));
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException(ErrorCode.ALREADY_LIKED);
        }
        pairingRepository.increaseLikeCount(pairingId);
        return new LikeResponse(pairingId, true, currentLikeCount(pairingId));
    }

    @Transactional
    public LikeResponse unlike(Long pairingId, Long userId) {
        if (!pairingRepository.existsById(pairingId)) {
            throw new BusinessException(ErrorCode.PAIRING_NOT_FOUND);
        }
        PairingLike like = pairingLikeRepository.findByPairingIdAndUserId(pairingId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_LIKED));
        pairingLikeRepository.delete(like);
        pairingRepository.decreaseLikeCount(pairingId);   // 실행 전 delete 가 먼저 DB 에 반영됨 (flushAutomatically)
        return new LikeResponse(pairingId, false, currentLikeCount(pairingId));
    }

    /** 마이 페이지 - 내가 좋아요한 조합 (최근 좋아요 순) */
    @Transactional(readOnly = true)
    public PageResponse<MyLikeResponse> getMyLikes(Long userId, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE));
        return PageResponse.of(pairingLikeRepository.findByUserIdOrderByIdDesc(userId, pageable),
                like -> new MyLikeResponse(like.getCreatedAt(), PairingResponse.of(like.getPairing(), true)));
    }

    private int currentLikeCount(Long pairingId) {
        return pairingRepository.findById(pairingId).map(Pairing::getLikeCount).orElse(0);
    }
}
