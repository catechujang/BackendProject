package com.pairing.global.config;

import com.pairing.user.domain.Role;
import com.pairing.user.domain.User;
import com.pairing.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 로컬 실행 시 테스트 계정 자동 생성 (local 프로필에서만 동작)
 *  - 관리자: admin / admin1234
 *  - 회원  : user1 / user1234
 */
@Slf4j
@Component
@Profile("local")
@RequiredArgsConstructor
public class LocalDataInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!userRepository.existsByLoginId("admin")) {
            User admin = User.builder()
                    .loginId("admin")
                    .password(passwordEncoder.encode("admin1234"))
                    .nickname("관리자")
                    .build();
            admin.changeRole(Role.ADMIN);
            userRepository.save(admin);
            log.info("[local] 관리자 계정 생성: admin / admin1234");
        }
        if (!userRepository.existsByLoginId("user1")) {
            userRepository.save(User.builder()
                    .loginId("user1")
                    .password(passwordEncoder.encode("user1234"))
                    .nickname("테스트회원")
                    .build());
            log.info("[local] 테스트 회원 생성: user1 / user1234");
        }
        // TODO: drink / food / cocktail 더미 데이터, TheCocktailDB 초기 적재
    }
}
