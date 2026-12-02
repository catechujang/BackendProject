package com.pairing.cocktail.repository;

import com.pairing.cocktail.domain.CocktailPairing;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CocktailPairingRepository extends JpaRepository<CocktailPairing, Long> {

    @Query("select cp from CocktailPairing cp join fetch cp.food where cp.cocktail.id = :cocktailId order by cp.id asc")
    List<CocktailPairing> findByCocktailIdWithFood(@Param("cocktailId") Long cocktailId);

    boolean existsByCocktailIdAndFoodId(Long cocktailId, Long foodId);

    /** 칵테일 삭제 시 함께 삭제 */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from CocktailPairing cp where cp.cocktail.id = :cocktailId")
    void deleteByCocktailId(@Param("cocktailId") Long cocktailId);
}
