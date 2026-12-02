package com.pairing.cocktail.dto;

import com.pairing.cocktail.domain.Cocktail;

import java.math.BigDecimal;
import java.util.List;

/** 칵테일 상세 (레시피 + 재료·용량) */
public record CocktailDetailResponse(
        Long cocktailId,
        String name,
        BigDecimal abv,
        String glass,
        String instructions,
        String imageUrl,
        List<Item> ingredients
) {
    public record Item(Long ingredientId, String name, String type, String amount) {
    }

    public static CocktailDetailResponse from(Cocktail c) {
        List<Item> items = c.getIngredients().stream()
                .sorted(java.util.Comparator.comparing(ci -> ci.getId() == null ? Long.MAX_VALUE : ci.getId()))
                .map(ci -> new Item(ci.getIngredient().getId(), ci.getIngredient().getName(),
                        ci.getIngredient().getType(), ci.getAmount()))
                .toList();
        return new CocktailDetailResponse(c.getId(), c.getName(), c.getAbv(), c.getGlass(),
                c.getInstructions(), c.getImageUrl(), items);
    }
}
