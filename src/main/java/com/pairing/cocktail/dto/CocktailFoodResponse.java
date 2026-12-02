package com.pairing.cocktail.dto;

import java.util.List;

/**
 * 칵테일 AI 안주 추천
 *
 * @param fromCache true 면 저장된 결과 (AI 호출 없음)
 * @param sample    true 면 AI 키가 없어 샘플 응답 (저장하지 않음)
 */
public record CocktailFoodResponse(Long cocktailId, String cocktailName, boolean fromCache, boolean sample,
                                   List<Food> foods) {

    public record Food(String foodName, String foodCategory, String reason) {
    }
}
