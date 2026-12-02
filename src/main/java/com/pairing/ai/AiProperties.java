package com.pairing.ai;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * application.yml 의 ai.* 값
 *
 * @param apiKey          Claude API 키 (환경 변수 AI_API_KEY). 비어 있으면 샘플 응답을 주는 StubAiPairingClient 사용
 * @param model           Claude 모델 ID
 * @param timeoutSeconds  AI 응답 대기 시간
 * @param maxResults      한 번에 추천받을 개수
 * @param ratePerHour     AI 호출 제한 - 회원은 회원 기준, 비회원은 IP 기준 1시간당 횟수 (DB 에 있는 검색은 제한 없음)
 * @param refusalFallback 안전 정책으로 응답이 거절되면 서버 측에서 다른 모델로 다시 시도 (Claude API 기능)
 */
@ConfigurationProperties(prefix = "ai")
public record AiProperties(
        String apiKey,
        @DefaultValue("claude-opus-5-5") String model,
        @DefaultValue("30") int timeoutSeconds,
        @DefaultValue("5") int maxResults,
        @DefaultValue("30") int ratePerHour,
        @DefaultValue("true") boolean refusalFallback
) {
    public boolean hasApiKey() {
        return apiKey != null && !apiKey.isBlank();
    }
}
