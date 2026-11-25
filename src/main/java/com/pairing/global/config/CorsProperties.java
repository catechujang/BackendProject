package com.pairing.global.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/** application.yml 의 cors.allowed-origins (쉼표로 여러 개 가능) */
@ConfigurationProperties(prefix = "cors")
public record CorsProperties(List<String> allowedOrigins) {
}
