package com.pairing.admin.controller;

import com.pairing.cocktail.dto.CocktailImportResult;
import com.pairing.cocktail.service.CocktailImportService;
import com.pairing.global.common.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "관리자 - 칵테일")
@RestController
@RequiredArgsConstructor
public class AdminCocktailImportController {

    private final CocktailImportService importService;

    @Operation(summary = "TheCocktailDB 칵테일 적재",
            description = "이름 첫 글자별로 조회해 아직 없는 칵테일만 저장 (수십 초 걸릴 수 있음). "
                    + "letters 를 비우면 a~z, 0~9 전체")
    @PostMapping("/api/admin/cocktails/import")
    public ApiResponse<CocktailImportResult> importCocktails(
            @Parameter(description = "예: abc") @RequestParam(required = false) String letters) {
        return ApiResponse.ok(importService.importByLetters(letters));
    }
}
