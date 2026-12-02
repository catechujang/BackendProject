package com.pairing.admin.controller;

import com.pairing.admin.dto.CocktailRequest;
import com.pairing.admin.dto.IngredientRequest;
import com.pairing.admin.service.AdminCocktailService;
import com.pairing.cocktail.dto.CocktailDetailResponse;
import com.pairing.cocktail.dto.IngredientResponse;
import com.pairing.global.common.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@Tag(name = "관리자 - 칵테일")
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminCocktailController {

    private final AdminCocktailService service;

    @Operation(summary = "칵테일 등록")
    @PostMapping("/cocktails")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CocktailDetailResponse> createCocktail(@Valid @RequestBody CocktailRequest req) {
        return ApiResponse.ok(service.createCocktail(req));
    }

    @Operation(summary = "칵테일 수정 (재료 목록은 통째로 교체)")
    @PutMapping("/cocktails/{cocktailId}")
    public ApiResponse<CocktailDetailResponse> updateCocktail(@PathVariable Long cocktailId,
                                                              @Valid @RequestBody CocktailRequest req) {
        return ApiResponse.ok(service.updateCocktail(cocktailId, req));
    }

    @Operation(summary = "칵테일 삭제 (AI 안주 추천 결과도 함께 삭제)")
    @DeleteMapping("/cocktails/{cocktailId}")
    public ApiResponse<Void> deleteCocktail(@PathVariable Long cocktailId) {
        service.deleteCocktail(cocktailId);
        return ApiResponse.ok();
    }

    @Operation(summary = "재료 등록 (이름 중복 불가, 대소문자 무시)")
    @PostMapping("/ingredients")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<IngredientResponse> createIngredient(@Valid @RequestBody IngredientRequest req) {
        return ApiResponse.ok(service.createIngredient(req));
    }

    @Operation(summary = "재료 수정")
    @PutMapping("/ingredients/{ingredientId}")
    public ApiResponse<IngredientResponse> updateIngredient(@PathVariable Long ingredientId,
                                                            @Valid @RequestBody IngredientRequest req) {
        return ApiResponse.ok(service.updateIngredient(ingredientId, req));
    }

    @Operation(summary = "재료 삭제 (칵테일에서 사용 중이면 409)")
    @DeleteMapping("/ingredients/{ingredientId}")
    public ApiResponse<Void> deleteIngredient(@PathVariable Long ingredientId) {
        service.deleteIngredient(ingredientId);
        return ApiResponse.ok();
    }
}
