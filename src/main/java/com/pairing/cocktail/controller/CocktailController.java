package com.pairing.cocktail.controller;

import com.pairing.cocktail.dto.CocktailDetailResponse;
import com.pairing.cocktail.dto.CocktailFoodResponse;
import com.pairing.cocktail.dto.CocktailListResponse;
import com.pairing.cocktail.dto.IngredientResponse;
import com.pairing.cocktail.service.CocktailFoodService;
import com.pairing.cocktail.service.CocktailService;
import com.pairing.global.common.ApiResponse;
import com.pairing.global.common.PageResponse;
import com.pairing.global.security.LoginUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "칵테일")
@RestController
@RequiredArgsConstructor
public class CocktailController {

    private final CocktailService cocktailService;
    private final CocktailFoodService cocktailFoodService;

    @Operation(summary = "칵테일 목록 (이름순, keyword 로 이름 검색)")
    @GetMapping("/api/cocktails")
    public ApiResponse<PageResponse<CocktailListResponse>> list(@RequestParam(required = false) String keyword,
                                                                @RequestParam(defaultValue = "0") int page,
                                                                @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(cocktailService.getList(keyword, page, size));
    }

    @Operation(summary = "보유 재료로 만들 수 있는 칵테일",
            description = "필요한 재료가 전부 고른 재료 안에 있는 칵테일. 예: ?ingredientIds=1,2,3 (최대 50개)")
    @GetMapping("/api/cocktails/makeable")
    public ApiResponse<List<CocktailListResponse>> makeable(
            @Parameter(description = "보유 재료 번호 목록") @RequestParam(required = false) List<Long> ingredientIds) {
        return ApiResponse.ok(cocktailService.getMakeable(ingredientIds));
    }

    @Operation(summary = "칵테일 상세 (레시피·재료)")
    @GetMapping("/api/cocktails/{cocktailId}")
    public ApiResponse<CocktailDetailResponse> detail(@PathVariable Long cocktailId) {
        return ApiResponse.ok(cocktailService.getDetail(cocktailId));
    }

    @Operation(summary = "칵테일에 어울리는 안주 (AI 추천)",
            description = "처음 요청하는 칵테일은 AI 를 호출하고 결과를 저장, 이후에는 저장된 결과로 바로 응답(fromCache=true). "
                    + "AI 호출은 회원별/IP별 1시간 횟수 제한(429, C008)")
    @GetMapping("/api/cocktails/{cocktailId}/food-recommendations")
    public ApiResponse<CocktailFoodResponse> foodRecommendations(@PathVariable Long cocktailId,
                                                                 @AuthenticationPrincipal LoginUser loginUser,
                                                                 HttpServletRequest request) {
        return ApiResponse.ok(cocktailFoodService.recommend(cocktailId, loginUser, request.getRemoteAddr()));
    }

    @Operation(summary = "재료 목록 (이름순, keyword 로 검색)")
    @GetMapping("/api/ingredients")
    public ApiResponse<List<IngredientResponse>> ingredients(@RequestParam(required = false) String keyword) {
        return ApiResponse.ok(cocktailService.getIngredients(keyword));
    }
}
