package com.pairing.cocktail.external;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;

/**
 * TheCocktailDB 칵테일 한 건 (필요한 값만)
 * 원본 JSON 은 strIngredient1~15, strMeasure1~15 처럼 번호가 붙은 필드로 재료를 줍니다.
 */
public record CocktailDbDrink(String externalId, String name, String glass, String instructions,
                              String imageUrl, List<IngredientLine> ingredients) {

    public record IngredientLine(String name, String measure) {
    }

    static final int MAX_INGREDIENTS = 15;

    public static CocktailDbDrink from(JsonNode node) {
        List<IngredientLine> lines = new ArrayList<>();
        for (int i = 1; i <= MAX_INGREDIENTS; i++) {
            String ingredient = text(node, "strIngredient" + i);
            if (ingredient != null) {
                lines.add(new IngredientLine(ingredient, text(node, "strMeasure" + i)));
            }
        }
        return new CocktailDbDrink(text(node, "idDrink"), text(node, "strDrink"), text(node, "strGlass"),
                text(node, "strInstructions"), text(node, "strDrinkThumb"), lines);
    }

    private static String text(JsonNode node, String field) {
        JsonNode v = node.get(field);
        if (v == null || v.isNull()) {
            return null;
        }
        String s = v.asText().strip();
        return s.isEmpty() ? null : s;
    }
}
