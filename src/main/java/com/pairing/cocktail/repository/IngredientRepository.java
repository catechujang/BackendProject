package com.pairing.cocktail.repository;

import com.pairing.cocktail.domain.Ingredient;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface IngredientRepository extends JpaRepository<Ingredient, Long> {

    Optional<Ingredient> findByName(String name);

    /** MySQL 기본 정렬 규칙(utf8mb4_unicode_ci)은 대소문자를 구분하지 않으므로 같은 기준으로 찾기 */
    Optional<Ingredient> findFirstByNameIgnoreCase(String name);

    List<Ingredient> findAllByOrderByNameAsc();

    List<Ingredient> findByNameContainingIgnoreCaseOrderByNameAsc(String keyword);
}
