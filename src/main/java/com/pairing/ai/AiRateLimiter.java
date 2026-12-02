package com.pairing.ai;

import com.pairing.global.exception.BusinessException;
import com.pairing.global.exception.ErrorCode;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * AI 호출 횟수 제한 (1시간 단위, 서버 메모리 기준).
 * 회원은 "u:{userId}", 비회원은 "ip:{IP}" 를 키로 사용합니다.
 * 서버를 여러 대로 늘리면 Redis 등 공용 저장소로 바꿔야 합니다.
 */
@Component
public class AiRateLimiter {

    private static final long HOUR_MILLIS = 3_600_000L;
    private static final int CLEANUP_SIZE = 10_000;

    private final int limitPerHour;
    private final Clock clock;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    @org.springframework.beans.factory.annotation.Autowired
    public AiRateLimiter(AiProperties props) {
        this(props.ratePerHour(), Clock.systemDefaultZone());
    }

    AiRateLimiter(int limitPerHour, Clock clock) {
        this.limitPerHour = limitPerHour;
        this.clock = clock;
    }

    /** 1회 사용. 한도를 넘으면 429 (C008) */
    public void acquire(String key) {
        long hour = clock.millis() / HOUR_MILLIS;
        Window window = windows.compute(key, (k, w) ->
                (w == null || w.hour() != hour) ? new Window(hour, 1) : new Window(hour, w.count() + 1));
        if (windows.size() > CLEANUP_SIZE) {
            windows.values().removeIf(w -> w.hour() != hour);
        }
        if (window.count() > limitPerHour) {
            throw new BusinessException(ErrorCode.TOO_MANY_REQUESTS);
        }
    }

    public static String keyOf(Long userId, String ip) {
        return userId != null ? "u:" + userId : "ip:" + ip;
    }

    private record Window(long hour, int count) {
    }
}
