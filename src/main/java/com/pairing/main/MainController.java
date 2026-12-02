package com.pairing.main;

import com.pairing.global.common.ApiResponse;
import com.pairing.global.security.LoginUser;
import com.pairing.pairing.service.PairingQueryService;
import com.pairing.post.service.PostService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** 메인 화면 (docs/DECISIONS.md A12) */
@Tag(name = "메인")
@RestController
@RequiredArgsConstructor
public class MainController {

    static final int PAIRING_SIZE = 10;
    static final int POST_SIZE = 5;

    private final PairingQueryService pairingQueryService;
    private final PostService postService;

    @Operation(summary = "메인 화면 데이터",
            description = "인기 조합 10개(전체·이번 주), 최신 개념글 5개, 최신 글 5개")
    @GetMapping("/api/main")
    public ApiResponse<MainResponse> main(@AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.ok(new MainResponse(
                pairingQueryService.getRanking("all", PAIRING_SIZE, loginUser),
                pairingQueryService.getRanking("week", PAIRING_SIZE, loginUser),
                postService.getList(true, null, null, 0, POST_SIZE).content(),
                postService.getList(false, null, null, 0, POST_SIZE).content()));
    }
}
