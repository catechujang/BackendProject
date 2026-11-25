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

    Page<Cocktail> findByNameContaining(String keyword, Pageable pageable);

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

    boolean existsByExternalId(String externalId);
}
