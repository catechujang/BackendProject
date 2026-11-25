package com.pairing.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pairing.global.security.JwtProvider;
import com.pairing.user.domain.Role;
import com.pairing.user.domain.User;
import com.pairing.user.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * API 통합 테스트 공통 부모.
 * 테스트마다 트랜잭션이 롤백되어 데이터가 남지 않습니다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public abstract class ApiTestSupport {

    @Autowired protected MockMvc mockMvc;
    @Autowired protected ObjectMapper objectMapper;
    @Autowired protected UserRepository userRepository;
    @Autowired protected PasswordEncoder passwordEncoder;
    @Autowired protected JwtProvider jwtProvider;

    protected User createUser(String loginId, String nickname) {
        return userRepository.save(User.builder()
                .loginId(loginId)
                .password(passwordEncoder.encode("password1"))
                .nickname(nickname)
                .build());
    }

    protected User createAdmin(String loginId) {
        User admin = createUser(loginId, loginId + "닉");
        admin.changeRole(Role.ADMIN);
        // 인증 필터가 매 요청 DB 에서 권한을 읽으므로 바로 반영
        return userRepository.saveAndFlush(admin);
    }

    /** "Bearer {token}" 헤더 값 */
    protected String bearer(User user) {
        return "Bearer " + jwtProvider.createAccessToken(user.getId(), user.getRole());
    }

    protected String json(Object body) throws Exception {
        return objectMapper.writeValueAsString(body);
    }
}
