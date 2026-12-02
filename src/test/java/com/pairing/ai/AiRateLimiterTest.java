package com.pairing.ai;

import com.pairing.global.exception.BusinessException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AiRateLimiterTest {

    @Test
    void 한시간_한도를_넘으면_429_이고_다음_시간에는_초기화된다() {
        Clock first = Clock.fixed(Instant.parse("2026-01-01T10:10:00Z"), ZoneId.of("UTC"));
        AiRateLimiter limiter = new AiRateLimiter(2, first);

        limiter.acquire("ip:1.1.1.1");
        limiter.acquire("ip:1.1.1.1");
        assertThatThrownBy(() -> limiter.acquire("ip:1.1.1.1"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("요청이 너무 많습니다");

        // 다른 사용자는 영향 없음
        assertThatCode(() -> limiter.acquire("u:7")).doesNotThrowAnyException();

        AiRateLimiter nextHour = new AiRateLimiter(2, Clock.offset(first, java.time.Duration.ofHours(1)));
        assertThatCode(() -> nextHour.acquire("ip:1.1.1.1")).doesNotThrowAnyException();
    }

    @Test
    void 키는_회원이면_회원번호_비회원이면_IP() {
        org.assertj.core.api.Assertions.assertThat(AiRateLimiter.keyOf(3L, "1.1.1.1")).isEqualTo("u:3");
        org.assertj.core.api.Assertions.assertThat(AiRateLimiter.keyOf(null, "1.1.1.1")).isEqualTo("ip:1.1.1.1");
    }
}
