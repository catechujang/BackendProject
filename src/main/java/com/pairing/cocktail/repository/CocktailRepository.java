package com.pairing.cocktail.repository;

import com.pairing.cocktail.domain.Cocktail;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CocktailRepository extends JpaRepository<Cocktail, Long> {

    Page<Cocktail> findByNameContainingIgnoreCase(String keyword, Pageable pageable);

    Page<Cocktail> findAllBy(Pageable pageable);

    /** 상세 - 재료까지 한 번에 */
    @Query("""
            select distinct c from Cocktail c
            left join fetch c.ingredients ci
            left join fetch ci.ingredient
            where c.id = :id
            """)
    Optional<Cocktail> findDetailById(@Param("id") Long id);

    /**
     * 보유 재료로 만들 수 있는 칵테일
     * = 필요한 재료가 전부 내가 고른 재료 안에 포함된 칵테일
     */
    @Query("""
            select c from Cocktail c
            where not exists (
                select 1 from CocktailIngredient ci
                where ci.cocktail = c and ci.ingredient.id not in :ingredientIds
            )
            and exists (select 1 from CocktailIngredient ci2 where ci2.cocktail = c)
            """)
    List<Cocktail> findMakeableWith(@Param("ingredientIds") Collection<Long> ingredientIds);

    /**
     * 서비스에서는 이 메서드를 사용하세요.
     * 재료를 하나도 고르지 않으면 SQL 이 "not in ()" 이 되어 오류가 나므로 빈 목록을 바로 반환합니다.
     */
    default List<Cocktail> findMakeable(Collection<Long> ingredientIds) {
        if (ingredientIds == null || ingredientIds.isEmpty()) {
            return List.of();
        }
        return findMakeableWith(ingredientIds);
    }

    boolean existsByExternalId(String externalId);

    /** 재료 삭제 가능 여부 확인용 */
    @Query("select count(ci) > 0 from CocktailIngredient ci where ci.ingredient.id = :ingredientId")
    boolean isIngredientUsed(@Param("ingredientId") Long ingredientId);
}
