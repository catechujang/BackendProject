package com.pairing.user.controller;

import com.pairing.global.common.ApiResponse;
import com.pairing.global.exception.BusinessException;
import com.pairing.global.exception.ErrorCode;
import com.pairing.global.security.LoginUser;
import com.pairing.user.dto.MyInfoResponse;
import com.pairing.user.repository.UserRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 마이 페이지.
 * TODO: 내가 쓴 글(/me/posts), 좋아요한 조합(/me/likes) 추가 → UserService 로 분리
 */
@Tag(name = "마이 페이지")
@RestController
@RequestMapping("/api/users/me")
@RequiredArgsConstructor
public class UserController {

    private final UserRepository userRepository;

    @Operation(summary = "내 정보 조회 (토큰 확인용으로도 사용)")
    @GetMapping
    @Transactional(readOnly = true)
    public ApiResponse<MyInfoResponse> me(@AuthenticationPrincipal LoginUser loginUser) {
        return userRepository.findById(loginUser.userId())
                .map(MyInfoResponse::from)
                .map(ApiResponse::ok)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
    }
}
