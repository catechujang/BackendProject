package com.pairing.pairing.repository;

import com.pairing.pairing.domain.PairingLike;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PairingLikeRepository extends JpaRepository<PairingLike, Long> {

    boolean existsByPairingIdAndUserId(Long pairingId, Long userId);

    Optional<PairingLike> findByPairingIdAndUserId(Long pairingId, Long userId);

    /** 마이 페이지 - 내가 좋아요한 조합 */
    @EntityGraph(attributePaths = {"pairing", "pairing.drink", "pairing.food"})
    Page<PairingLike> findByUserIdOrderByIdDesc(Long userId, Pageable pageable);
}
