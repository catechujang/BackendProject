package com.pairing.pairing.controller;

import com.pairing.global.common.ApiResponse;
import com.pairing.global.exception.BusinessException;
import com.pairing.global.exception.ErrorCode;
import com.pairing.global.security.LoginUser;
import com.pairing.pairing.dto.PairingSearchResponse;
import com.pairing.pairing.service.PairingSearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

@Tag(name = "AI 페어링")
@RestController
@RequestMapping("/api/pairings")
@RequiredArgsConstructor
public class PairingController {

    private final PairingSearchService searchService;

    @Operation(summary = "AI 페어링 검색 (술 ↔ 안주)",
            description = "drink 또는 food 중 하나만 입력. 처음 검색하는 이름은 AI 를 호출하고(수 초 소요) 결과를 저장, "
                    + "이후 같은 이름은 저장된 결과로 바로 응답(fromCache=true). "
                    + "AI 호출은 회원별/IP별 1시간 횟수 제한(429, C008)")
    @GetMapping("/search")
    public ApiResponse<PairingSearchResponse> search(
            @Parameter(description = "술 이름 (예: 소주)") @RequestParam(required = false) String drink,
            @Parameter(description = "안주 이름 (예: 삼겹살)") @RequestParam(required = false) String food,
            @AuthenticationPrincipal LoginUser loginUser,
            HttpServletRequest request) {
        boolean hasDrink = StringUtils.hasText(drink);
        boolean hasFood = StringUtils.hasText(food);
        if (hasDrink == hasFood) {
            throw new BusinessException(ErrorCode.PAIRING_QUERY_REQUIRED);
        }
        String ip = request.getRemoteAddr();
        return ApiResponse.ok(hasDrink
                ? searchService.searchByDrink(drink, loginUser, ip)
                : searchService.searchByFood(food, loginUser, ip));
    }
}
