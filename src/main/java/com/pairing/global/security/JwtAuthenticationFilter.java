package com.pairing.global.security;

import com.pairing.global.exception.ErrorCode;
import com.pairing.user.domain.User;
import com.pairing.user.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

/**
 * Authorization: Bearer {token} 헤더를 읽어 인증 정보를 등록합니다.
 * 토큰이 없거나 잘못되면 그냥 비회원으로 통과시키고,
 * 로그인이 필요한 URL 이면 SecurityConfig 규칙에 따라 401 이 납니다.
 *
 * 토큰이 유효해도 DB 에서 회원 상태를 다시 확인합니다.
 *  - 정지(BANNED)된 회원 → 토큰 유효기간이 남아 있어도 인증하지 않음
 *  - 권한(role)은 토큰이 아니라 DB 값을 사용 → 관리자가 권한을 바꾸면 즉시 반영
 * 인증 실패 사유는 request attribute 에 담아 401 응답(SecurityErrorHandlers)에서 사용합니다.
 */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    /** 401 응답 시 어떤 에러 코드로 내려줄지 (ErrorCode) */
    public static final String AUTH_ERROR_ATTRIBUTE = "authErrorCode";

    private static final String BEARER = "Bearer ";

    private final JwtProvider jwtProvider;
    private final UserRepository userRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);

        if (header != null && header.startsWith(BEARER)) {
            authenticate(request, header.substring(BEARER.length()));
        }
        chain.doFilter(request, response);
    }

    private void authenticate(HttpServletRequest request, String token) {
        Optional<LoginUser> parsed = jwtProvider.parse(token);
        if (parsed.isEmpty()) {
            request.setAttribute(AUTH_ERROR_ATTRIBUTE, ErrorCode.INVALID_TOKEN);   // 만료·위조 토큰
            return;
        }

        Optional<User> found = userRepository.findById(parsed.get().userId());
        if (found.isEmpty()) {
            request.setAttribute(AUTH_ERROR_ATTRIBUTE, ErrorCode.INVALID_TOKEN);   // 탈퇴·삭제된 회원
            return;
        }
        User user = found.get();
        if (user.isBanned()) {
            request.setAttribute(AUTH_ERROR_ATTRIBUTE, ErrorCode.BANNED_USER);
            return;
        }

        LoginUser loginUser = new LoginUser(user.getId(), user.getRole());
        var authority = new SimpleGrantedAuthority("ROLE_" + user.getRole().name());
        var auth = new UsernamePasswordAuthenticationToken(loginUser, null, List.of(authority));
        SecurityContextHolder.getContext().setAuthentication(auth);
    }
}
