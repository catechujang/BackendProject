package com.pairing.admin.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

/** 관리자 - 칵테일 등록/수정 (재료 목록은 통째로 교체) */
public record CocktailRequest(
        @NotBlank @Size(max = 100) String name,
        @DecimalMin("0.0") @DecimalMax("100.0") BigDecimal abv,
        @Size(max = 50) String glass,
        @NotBlank String instructions,
        @Size(max = 255) String imageUrl,
        @NotEmpty @Valid List<Item> ingredients
) {
    public record Item(@NotNull Long ingredientId, @Size(max = 50) String amount) {
    }
}
