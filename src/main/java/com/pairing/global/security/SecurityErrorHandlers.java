package com.pairing.global.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pairing.global.common.ApiResponse;
import com.pairing.global.exception.ErrorCode;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** 필터 단계에서 막힌 요청도 공통 응답 형식(JSON)으로 내려줍니다. */
@Component
@RequiredArgsConstructor
public class SecurityErrorHandlers {

    private final ObjectMapper objectMapper;

    /**
     * 로그인이 필요한데 인증이 안 됨 → 401 (정지 회원은 403)
     *  - 토큰 없음        : C002 (로그인 필요)
     *  - 만료·위조 토큰   : U006 (프론트는 이 코드를 받으면 토큰을 지우고 재로그인 유도)
     *  - 정지된 회원      : U004
     */
    public AuthenticationEntryPoint entryPoint() {
        return (request, response, e) -> {
            Object code = request.getAttribute(JwtAuthenticationFilter.AUTH_ERROR_ATTRIBUTE);
            write(response, code instanceof ErrorCode errorCode ? errorCode : ErrorCode.UNAUTHORIZED);
        };
    }

    /** 로그인은 했지만 권한 부족 (예: 일반 회원이 /api/admin 접근) → 403 */
    public AccessDeniedHandler accessDeniedHandler() {
        return (request, response, e) -> write(response, ErrorCode.FORBIDDEN);
    }

    private void write(HttpServletResponse response, ErrorCode code) throws IOException {
        response.setStatus(code.getStatus().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(response.getWriter(), ApiResponse.fail(code.getCode(), code.getMessage()));
    }
}
