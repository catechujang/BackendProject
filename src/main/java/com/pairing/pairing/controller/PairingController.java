package com.pairing.pairing.controller;

import com.pairing.global.common.ApiResponse;
import com.pairing.global.exception.BusinessException;
import com.pairing.global.exception.ErrorCode;
import com.pairing.global.security.LoginUser;
import com.pairing.pairing.dto.LikeResponse;
import com.pairing.pairing.dto.PairingResponse;
import com.pairing.pairing.dto.PairingSearchResponse;
import com.pairing.pairing.dto.RankingResponse;
import com.pairing.pairing.service.PairingLikeService;
import com.pairing.pairing.service.PairingQueryService;
import com.pairing.pairing.service.PairingSearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "AI 페어링")
@RestController
@RequestMapping("/api/pairings")
@RequiredArgsConstructor
public class PairingController {

    private final PairingSearchService searchService;
    private final PairingQueryService queryService;
    private final PairingLikeService likeService;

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

    @Operation(summary = "인기 조합 랭킹",
            description = "period=all: 전체 기간 좋아요 수 / period=week: 최근 7일 동안 받은 좋아요 수. 좋아요 0개인 조합은 제외")
    @GetMapping("/ranking")
    public ApiResponse<List<RankingResponse>> ranking(
            @Parameter(description = "all(기본) 또는 week") @RequestParam(defaultValue = "all") String period,
            @Parameter(description = "개수 (최대 50)") @RequestParam(defaultValue = "10") int size,
            @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.ok(queryService.getRanking(period, size, loginUser));
    }

    @Operation(summary = "조합 상세")
    @GetMapping("/{pairingId}")
    public ApiResponse<PairingResponse> detail(@PathVariable Long pairingId,
                                               @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.ok(queryService.getDetail(pairingId, loginUser));
    }

    @Operation(summary = "조합 좋아요 (회원, 1인 1회)")
    @PostMapping("/{pairingId}/likes")
    public ApiResponse<LikeResponse> like(@PathVariable Long pairingId,
                                          @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.ok(likeService.like(pairingId, loginUser.userId()));
    }

    @Operation(summary = "조합 좋아요 취소 (회원)")
    @DeleteMapping("/{pairingId}/likes")
    public ApiResponse<LikeResponse> unlike(@PathVariable Long pairingId,
                                            @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.ok(likeService.unlike(pairingId, loginUser.userId()));
    }
}
