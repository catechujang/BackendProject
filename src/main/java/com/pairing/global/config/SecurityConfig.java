package com.pairing.global.config;

import com.pairing.global.security.JwtAuthenticationFilter;
import com.pairing.global.security.SecurityErrorHandlers;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * URL 별 접근 권한 - 기획서 "메뉴별 권한" 표 기준
 *
 *  비회원 가능 : 회원가입/로그인, AI 페어링 검색, 인기 조합 랭킹, 게시판 열람·검색,
 *               게시 글 작성/수정/삭제(닉네임+비밀번호), 칵테일 열람·재료 검색·AI 안주 추천
 *  회원 이상   : 마이 페이지, 조합 좋아요, 댓글 작성·삭제, 추천·비추천
 *  관리자      : /api/admin/**
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final SecurityErrorHandlers securityErrorHandlers;
    private final CorsProperties corsProperties;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(securityErrorHandlers.entryPoint())
                        .accessDeniedHandler(securityErrorHandlers.accessDeniedHandler()))
                .authorizeHttpRequests(auth -> auth
                        // 문서 / 프리플라이트 / 스프링 기본 에러 경로
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/error").permitAll()
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                        // 관리자
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")

                        // 인증
                        .requestMatchers("/api/auth/**").permitAll()

                        // 회원 전용 (아래 permitAll 보다 먼저 선언해야 함)
                        .requestMatchers("/api/users/me/**").authenticated()
                        .requestMatchers("/api/pairings/*/likes").authenticated()
                        .requestMatchers("/api/posts/*/votes").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/posts/*/comments").authenticated()
                        .requestMatchers(HttpMethod.DELETE, "/api/comments/**").authenticated()

                        // 비회원도 가능
                        .requestMatchers(HttpMethod.GET, "/api/main").permitAll()          // 메인 (인기 조합 + 개념글 미리보기)
                        .requestMatchers(HttpMethod.GET, "/api/pairings/**").permitAll()
                        .requestMatchers("/api/posts/**").permitAll()   // 비회원 글쓰기 포함 (작성자 확인은 서비스에서)
                        .requestMatchers(HttpMethod.GET, "/api/cocktails/**", "/api/ingredients/**").permitAll()

                        // 위에 없는 URL 은 기본적으로 로그인 필요.
                        // 비회원용 API 를 새로 만들면 여기에 permitAll 을 추가하세요.
                        .anyRequest().authenticated())
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    /**
     * JwtAuthenticationFilter 는 @Component 라서 스프링 부트가 서블릿 필터로도 자동 등록합니다.
     * Security 필터 체인 안에서만 동작하도록 자동 등록을 끕니다 (중복 실행·순서 꼬임 방지).
     */
    @Bean
    public FilterRegistrationBean<JwtAuthenticationFilter> jwtFilterRegistration(JwtAuthenticationFilter filter) {
        FilterRegistrationBean<JwtAuthenticationFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(corsProperties.allowedOrigins());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
