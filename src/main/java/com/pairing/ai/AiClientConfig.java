package com.pairing.ai;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** ai.api-key 유무에 따라 실제 Claude 클라이언트 또는 샘플 클라이언트를 등록 */
@Slf4j
@Configuration
public class AiClientConfig {

    @Bean
    public AiPairingClient aiPairingClient(AiProperties props) {
        if (props.hasApiKey()) {
            log.info("AI 페어링: Claude API 사용 (model={})", props.model());
            return new ClaudeAiPairingClient(props);
        }
        log.warn("AI 페어링: AI_API_KEY 가 없어 샘플 응답(StubAiPairingClient)으로 동작합니다.");
        return new StubAiPairingClient(props.maxResults());
    }
}
