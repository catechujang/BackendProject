package com.pairing.ai;

import java.util.List;

/**
 * AI 페어링 추천 클라이언트.
 *  - ClaudeAiPairingClient : 실제 Claude API 호출 (ai.api-key 가 있을 때)
 *  - StubAiPairingClient   : API 키가 없을 때 샘플 응답 (로컬 개발·테스트용, AI 비용 없음)
 *
 * 입력이 술/안주가 아니라고 판단되면 items 가 빈 목록입니다.
 */
public interface AiPairingClient {

    /** 술 → 어울리는 안주 */
    Recommendations recommendFoodsForDrink(String drinkName);

    /** 안주 → 어울리는 술 */
    Recommendations recommendDrinksForFood(String foodName);

    /** 칵테일 → 어울리는 안주 (재료를 함께 넘겨 정확도를 높임) */
    Recommendations recommendFoodsForCocktail(String cocktailName, List<String> ingredientNames);

    /** 샘플 응답 클라이언트인지 (true 면 결과를 "AI 검색 완료"로 표시하지 않음) */
    default boolean isSample() {
        return false;
    }

    /**
     * @param subjectCategory 검색한 술/안주 자체의 분류 (예: 소주 → "소주", 삼겹살 → "고기"). 칵테일 추천이면 null 가능
     * @param items           추천 목록 (입력이 술/안주가 아니면 빈 목록)
     */
    record Recommendations(String subjectCategory, List<Recommendation> items) {

        public static Recommendations empty() {
            return new Recommendations(null, List.of());
        }
    }

    /**
     * @param name     추천된 술 또는 안주 이름
     * @param category 분류 (예: 소주 / 고기)
     * @param reason   추천 이유
     */
    record Recommendation(String name, String category, String reason) {
    }
}
