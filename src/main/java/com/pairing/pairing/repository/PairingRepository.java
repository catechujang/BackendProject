package com.pairing.pairing.repository;

import com.pairing.pairing.domain.Pairing;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PairingRepository extends JpaRepository<Pairing, Long> {

    /** 술 이름으로 저장된 조합 조회 (AI 재호출 방지용 캐시 확인) */
    @Query("select p from Pairing p join fetch p.drink d join fetch p.food f where d.name = :drinkName")
    List<Pairing> findAllByDrinkName(@Param("drinkName") String drinkName);

    /** 안주 이름으로 저장된 조합 조회 */
    @Query("select p from Pairing p join fetch p.drink d join fetch p.food f where f.name = :foodName")
    List<Pairing> findAllByFoodName(@Param("foodName") String foodName);

    boolean existsByDrinkIdAndFoodId(Long drinkId, Long foodId);

    /** 인기 조합 랭킹 */
    @Query("select p from Pairing p join fetch p.drink join fetch p.food order by p.likeCount desc, p.id asc")
    List<Pairing> findRanking(Pageable pageable);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Pairing p set p.likeCount = p.likeCount + 1 where p.id = :id")
    void increaseLikeCount(@Param("id") Long id);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Pairing p set p.likeCount = p.likeCount - 1 where p.id = :id and p.likeCount > 0")
    void decreaseLikeCount(@Param("id") Long id);
}
