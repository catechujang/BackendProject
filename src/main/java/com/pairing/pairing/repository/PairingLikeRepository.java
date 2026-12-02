package com.pairing.pairing.repository;

import com.pairing.pairing.domain.PairingLike;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;
import java.util.Set;

public interface PairingLikeRepository extends JpaRepository<PairingLike, Long> {

    boolean existsByPairingIdAndUserId(Long pairingId, Long userId);

    /** 목록에서 "내가 좋아요한 조합" 표시용 - 주어진 조합 중 내가 좋아요한 id */
    @Query("select pl.pairing.id from PairingLike pl where pl.user.id = :userId and pl.pairing.id in :pairingIds")
    Set<Long> findLikedPairingIds(@Param("userId") Long userId, @Param("pairingIds") Collection<Long> pairingIds);

    Optional<PairingLike> findByPairingIdAndUserId(Long pairingId, Long userId);

    /** 마이 페이지 - 내가 좋아요한 조합 */
    @EntityGraph(attributePaths = {"pairing", "pairing.drink", "pairing.food"})
    Page<PairingLike> findByUserIdOrderByIdDesc(Long userId, Pageable pageable);
}
