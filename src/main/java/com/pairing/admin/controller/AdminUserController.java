package com.pairing.admin.controller;

import com.pairing.admin.dto.AdminUserResponse;
import com.pairing.admin.dto.RoleChangeRequest;
import com.pairing.admin.dto.StatusChangeRequest;
import com.pairing.admin.service.AdminUserService;
import com.pairing.global.common.ApiResponse;
import com.pairing.global.common.PageResponse;
import com.pairing.global.security.LoginUser;
import com.pairing.user.domain.UserStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "관리자 - 회원")
@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final AdminUserService adminUserService;

    @Operation(summary = "회원 목록 (최근 가입 순, 아이디·닉네임 검색, 상태 필터)")
    @GetMapping
    public ApiResponse<PageResponse<AdminUserResponse>> users(@RequestParam(required = false) String keyword,
                                                              @RequestParam(required = false) UserStatus status,
                                                              @RequestParam(defaultValue = "0") int page,
                                                              @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(adminUserService.getUsers(keyword, status, page, size));
    }

    @Operation(summary = "권한 변경 (USER / ADMIN, 본인 불가)")
    @PatchMapping("/{userId}/role")
    public ApiResponse<AdminUserResponse> changeRole(@PathVariable Long userId,
                                                     @Valid @RequestBody RoleChangeRequest req,
                                                     @AuthenticationPrincipal LoginUser admin) {
        return ApiResponse.ok(adminUserService.changeRole(userId, req.role(), admin.userId()));
    }

    @Operation(summary = "정지 / 정지 해제 (BANNED / ACTIVE, 본인 불가)",
            description = "정지된 회원은 로그인 불가, 이미 발급된 토큰도 다음 요청부터 403(U004)")
    @PatchMapping("/{userId}/status")
    public ApiResponse<AdminUserResponse> changeStatus(@PathVariable Long userId,
                                                       @Valid @RequestBody StatusChangeRequest req,
                                                       @AuthenticationPrincipal LoginUser admin) {
        return ApiResponse.ok(adminUserService.changeStatus(userId, req.status(), admin.userId()));
    }
}
