package com.pairing.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pairing.ai.AiPairingClient.Recommendations;
import com.pairing.global.exception.BusinessException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 실제 Claude API 대신 로컬 가짜 서버로
 * SDK 가 보내는 요청 형식과 응답 처리(구조화 출력 파싱, 거절·오류 처리)를 검증합니다. (AI 비용 없음)
 */
class ClaudeAiPairingClientTest {

    private final ObjectMapper om = new ObjectMapper();
    private HttpServer server;
    private final AtomicReference<String> requestBody = new AtomicReference<>();
    private final AtomicReference<String> betaHeader = new AtomicReference<>();
    private final AtomicReference<String> apiKeyHeader = new AtomicReference<>();
    private volatile int status = 200;
    private volatile String responseBody;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/messages", exchange -> {
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            betaHeader.set(exchange.getRequestHeaders().getFirst("anthropic-beta"));
            apiKeyHeader.set(exchange.getRequestHeaders().getFirst("x-api-key") + "|"
                    + exchange.getRequestHeaders().getFirst("Authorization"));
            byte[] bytes = responseBody.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private ClaudeAiPairingClient client(boolean fallback) {
        AiProperties props = new AiProperties("test-key", "claude-opus-5-5", 5, 5, 30, fallback);
        return new ClaudeAiPairingClient(props, "http://127.0.0.1:" + server.getAddress().getPort());
    }

    private String message(String stopReason, String structuredJson) throws Exception {
        return om.writeValueAsString(om.createObjectNode()
                .put("id", "msg_test")
                .put("type", "message")
                .put("role", "assistant")
                .put("model", "claude-opus-5-5")
                .put("stop_reason", stopReason)
                .putNull("stop_sequence")
                .<com.fasterxml.jackson.databind.node.ObjectNode>set("usage", om.createObjectNode()
                        .put("input_tokens", 10).put("output_tokens", 20))
                .set("content", om.createArrayNode().add(om.createObjectNode()
                        .put("type", "text").put("text", structuredJson))));
    }

    @Test
    void 요청_형식과_구조화_응답_파싱() throws Exception {
        responseBody = message("end_turn", """
                {"subjectCategory":"소주","items":[
                  {"name":"삼겹살","category":"고기","reason":"기름진 맛을 소주가 깔끔하게 정리해 줍니다."},
                  {"name":"오뎅탕","category":"국물","reason":"따뜻한 국물이 잘 어울립니다."}]}""");

        Recommendations result = client(true).recommendFoodsForDrink("소주");

        assertThat(result.subjectCategory()).isEqualTo("소주");
        assertThat(result.items()).extracting(AiPairingClient.Recommendation::name).containsExactly("삼겹살", "오뎅탕");
        assertThat(result.items().get(0).category()).isEqualTo("고기");

        JsonNode req = om.readTree(requestBody.get());
        assertThat(req.path("model").asText()).isEqualTo("claude-opus-5-5");
        assertThat(req.path("max_tokens").asLong()).isEqualTo(16000L);
        assertThat(req.path("system").asText()).contains("페어링 전문가");
        assertThat(req.path("messages").get(0).path("content").asText()).contains("<input>소주</input>").contains("5개");
        assertThat(req.path("output_config").path("effort").asText()).isEqualTo("low");
        assertThat(req.path("output_config").path("format").path("type").asText()).isEqualTo("json_schema");
        assertThat(req.path("output_config").path("format").path("schema").toString()).contains("subjectCategory", "items");
        assertThat(req.has("thinking")).isFalse();
        assertThat(req.path("fallbacks").asText()).isEqualTo("default");
        assertThat(betaHeader.get()).isEqualTo("server-side-fallback-2026-07-01");
        assertThat(apiKeyHeader.get()).contains("test-key");
    }

    @Test
    void 대체_모델_옵션을_끄면_fallbacks_를_보내지_않는다() throws Exception {
        responseBody = message("end_turn", "{\"subjectCategory\":\"\",\"items\":[]}");

        Recommendations result = client(false).recommendDrinksForFood("자동차");

        assertThat(result.items()).isEmpty();
        assertThat(result.subjectCategory()).isNull();          // 빈 문자열 → null
        assertThat(om.readTree(requestBody.get()).has("fallbacks")).isFalse();
        assertThat(betaHeader.get()).isNull();
    }

    @Test
    void 칵테일_요청에는_재료가_포함된다() throws Exception {
        responseBody = message("end_turn", "{\"subjectCategory\":\"\",\"items\":[{\"name\":\"나초\",\"category\":\"스낵\",\"reason\":\"짭짤함\"}]}");

        client(true).recommendFoodsForCocktail("Mojito", List.of("Light rum", "Lime", "Mint"));

        assertThat(om.readTree(requestBody.get()).path("messages").get(0).path("content").asText())
                .contains("<input>Mojito</input>").contains("Light rum, Lime, Mint");
    }

    @Test
    void 안전_정책_거절이면_AI_오류() throws Exception {
        responseBody = message("refusal", "{\"subjectCategory\":\"\",\"items\":[]}");

        assertThatThrownBy(() -> client(true).recommendFoodsForDrink("소주"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("AI");
    }

    @Test
    void API_오류_응답이면_AI_오류() {
        status = 400;
        responseBody = "{\"type\":\"error\",\"error\":{\"type\":\"invalid_request_error\",\"message\":\"bad\"}}";

        assertThatThrownBy(() -> client(true).recommendFoodsForDrink("소주"))
                .isInstanceOf(BusinessException.class);
    }
}
