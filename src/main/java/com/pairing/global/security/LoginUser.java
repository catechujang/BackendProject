package com.pairing.global.security;

import com.pairing.user.domain.Role;

/**
 * 인증된 사용자 정보 (SecurityContext 의 principal).
 * 컨트롤러에서 @AuthenticationPrincipal LoginUser loginUser 로 받습니다.
 * 비회원이 요청하면 loginUser 는 null 입니다.
 */
public record LoginUser(Long userId, Role role) {
}
