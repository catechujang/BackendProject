package com.pairing.pairing.repository;

import com.pairing.pairing.domain.PairingLike;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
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

    /**
     * 주간 랭킹 - since 이후 받은 좋아요 수 기준 조합 번호와 좋아요 수
     * 반환: [pairingId(Long), likeCount(Long)]
     */
    @Query("""
            select pl.pairing.id, count(pl) from PairingLike pl
            where pl.createdAt >= :since
            group by pl.pairing.id
            order by count(pl) desc, pl.pairing.id asc
            """)
    List<Object[]> countLikesSince(@Param("since") LocalDateTime since, Pageable pageable);

    /** 관리자 - 조합 삭제 시 좋아요 먼저 삭제 */
    @org.springframework.data.jpa.repository.Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from PairingLike pl where pl.pairing.id = :pairingId")
    void deleteAllByPairingId(@Param("pairingId") Long pairingId);
}
