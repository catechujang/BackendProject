package com.pairing.pairing.repository;

import com.pairing.pairing.domain.Pairing;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PairingRepository extends JpaRepository<Pairing, Long> {

    /** 술 → 어울리는 안주 목록 (좋아요 많은 순) */
    @Query("""
            select p from Pairing p join fetch p.drink join fetch p.food
            where p.drink.id = :drinkId
            order by p.likeCount desc, p.id asc
            """)
    List<Pairing> findByDrinkIdWithFood(@Param("drinkId") Long drinkId);

    /** 안주 → 어울리는 술 목록 (좋아요 많은 순) */
    @Query("""
            select p from Pairing p join fetch p.drink join fetch p.food
            where p.food.id = :foodId
            order by p.likeCount desc, p.id asc
            """)
    List<Pairing> findByFoodIdWithDrink(@Param("foodId") Long foodId);

    Optional<Pairing> findByDrinkIdAndFoodId(Long drinkId, Long foodId);

    boolean existsByDrinkIdAndFoodId(Long drinkId, Long foodId);

    /** 술·안주까지 한 번에 (단건) */
    @Query("select p from Pairing p join fetch p.drink join fetch p.food where p.id = :id")
    Optional<Pairing> findWithDrinkAndFoodById(@Param("id") Long id);

    /** 여러 건을 술·안주까지 한 번에 (주간 랭킹용) */
    @Query("select p from Pairing p join fetch p.drink join fetch p.food where p.id in :ids")
    List<Pairing> findAllWithDrinkAndFoodByIdIn(@Param("ids") Collection<Long> ids);

    /** 인기 조합 랭킹 - 전체 기간 (좋아요 수) */
    @Query("""
            select p from Pairing p join fetch p.drink join fetch p.food
            where p.likeCount > 0
            order by p.likeCount desc, p.id asc
            """)
    List<Pairing> findRanking(Pageable pageable);

    // flushAutomatically : 실행 전에 아직 DB 에 반영 안 된 변경을 먼저 반영 (clear 로 변경이 사라지는 것 방지)
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Pairing p set p.likeCount = p.likeCount + 1 where p.id = :id")
    void increaseLikeCount(@Param("id") Long id);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Pairing p set p.likeCount = p.likeCount - 1 where p.id = :id and p.likeCount > 0")
    void decreaseLikeCount(@Param("id") Long id);
}
