package com.pairing.cocktail.dto;

import com.pairing.cocktail.domain.Ingredient;

public record IngredientResponse(Long ingredientId, String name, String type) {

    public static IngredientResponse from(Ingredient i) {
        return new IngredientResponse(i.getId(), i.getName(), i.getType());
    }
}
