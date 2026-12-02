package com.pairing.cocktail.dto;

import com.pairing.cocktail.domain.Cocktail;

import java.math.BigDecimal;

/** 칵테일 목록 한 줄 */
public record CocktailListResponse(Long cocktailId, String name, BigDecimal abv, String glass, String imageUrl) {

    public static CocktailListResponse from(Cocktail c) {
        return new CocktailListResponse(c.getId(), c.getName(), c.getAbv(), c.getGlass(), c.getImageUrl());
    }
}
