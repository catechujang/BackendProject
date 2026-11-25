package com.pairing.ai;

import java.util.List;

/**
 * AI 페어링 추천 클라이언트.
 * Claude / OpenAI 중 무엇을 쓰든 이 인터페이스만 구현하면 서비스 코드는 바뀌지 않습니다.
 *
 * 구현 시 팁
 *  - 프롬프트에서 응답을 JSON 배열로만 달라고 요청하고, ObjectMapper 로 Recommendation 리스트로 파싱
 *  - API 키는 application.yml 의 ai.api-key (환경 변수 AI_API_KEY) 로 주입, 코드에 직접 쓰지 않기
 *  - 호출 실패 시 BusinessException(ErrorCode.AI_API_ERROR)
 *
 * 사용 흐름 (PairingService)
 *  1. DB(pairing) 에 해당 술/안주 조합이 있으면 그대로 응답  ← AI 호출 없음
 *  2. 없으면 AI 호출 → drink / food / pairing 테이블에 저장 → 응답
 */
public interface AiPairingClient {

    /** 술 → 어울리는 안주 */
    List<Recommendation> recommendFoodsForDrink(String drinkName);

    /** 안주 → 어울리는 술 */
    List<Recommendation> recommendDrinksForFood(String foodName);

    /** 칵테일 → 어울리는 안주 (재료 정보를 함께 넘기면 정확도가 올라감) */
    List<Recommendation> recommendFoodsForCocktail(String cocktailName, List<String> ingredientNames);

    /**
     * @param name     추천된 술 또는 안주 이름
     * @param category 분류 (예: 소주 / 고기)
     * @param reason   추천 이유
     */
    record Recommendation(String name, String category, String reason) {
    }
}
