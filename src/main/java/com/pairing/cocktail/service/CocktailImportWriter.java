package com.pairing.cocktail.service;

import com.pairing.cocktail.domain.Cocktail;
import com.pairing.cocktail.domain.Ingredient;
import com.pairing.cocktail.external.CocktailDbDrink;
import com.pairing.cocktail.repository.CocktailRepository;
import com.pairing.cocktail.repository.IngredientRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;

/** 칵테일 1개 저장 (재료는 이름이 같으면 대소문자 무시하고 재사용) */
@Component
@RequiredArgsConstructor
public class CocktailImportWriter {

    private final CocktailRepository cocktailRepository;
    private final IngredientRepository ingredientRepository;

    /** @return 새로 저장했으면 true, 이미 있거나 필수값이 없으면 false */
    @Transactional
    public boolean saveIfAbsent(CocktailDbDrink drink) {
        if (drink.externalId() == null || drink.name() == null
                || cocktailRepository.existsByExternalId(drink.externalId())) {
            return false;
        }
        Cocktail cocktail = Cocktail.builder()
                .externalId(truncate(drink.externalId(), 20))
                .name(truncate(drink.name(), 100))
                .glass(truncate(drink.glass(), 50))
                .instructions(drink.instructions() == null ? "" : drink.instructions())
                .imageUrl(truncate(drink.imageUrl(), 255))
                .build();          // 도수(abv)는 TheCocktailDB 에 없음 → 비워 둠 (DECISIONS C3)

        Set<Long> added = new HashSet<>();
        for (CocktailDbDrink.IngredientLine line : drink.ingredients()) {
            Ingredient ingredient = getOrCreate(truncate(line.name(), 100));
            if (added.add(ingredient.getId())) {          // 같은 재료가 두 번 나오면 첫 번째만 (유니크 제약)
                cocktail.addIngredient(ingredient, truncate(line.measure(), 50));
            }
        }
        cocktailRepository.save(cocktail);
        return true;
    }

    private Ingredient getOrCreate(String name) {
        return ingredientRepository.findFirstByNameIgnoreCase(name)
                .orElseGet(() -> ingredientRepository.save(new Ingredient(name, null)));
    }

    private static String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        String v = value.strip();
        return v.length() > max ? v.substring(0, max) : v;
    }
}
