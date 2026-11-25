package com.pairing.ai;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** application.yml 의 ai.* 값 */
@ConfigurationProperties(prefix = "ai")
public record AiProperties(String provider, String apiKey) {
}
