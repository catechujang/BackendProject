package com.pairing;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

import java.util.TimeZone;

// JWT 로 직접 인증하므로 스프링 기본 사용자(user / 랜덤 비밀번호) 자동 생성은 끕니다.
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@ConfigurationPropertiesScan
public class PairingApplication {

    public static void main(String[] args) {
        // 서버(배포 환경은 보통 UTC)와 DB(Asia/Seoul) 시간대를 맞춤 → created_at 이 9시간 어긋나는 문제 방지
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Seoul"));
        SpringApplication.run(PairingApplication.class, args);
    }
}
