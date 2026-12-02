package com.pairing.ai;

import java.util.List;

/**
 * API 키가 없을 때 쓰는 샘플 응답 클라이언트 (로컬 개발용, AI 비용 없음).
 * 항상 같은 예시 목록을 돌려주며, 결과는 저장되지만 "AI 검색 완료"로 표시하지 않으므로
 * 나중에 실제 API 키를 넣으면 같은 검색어도 실제 AI 를 호출합니다.
 */
public class StubAiPairingClient implements AiPairingClient {

    private static final String REASON = "[샘플 응답] AI API 키가 설정되지 않아 예시 데이터를 보여줍니다.";

    private static final List<Recommendation> FOODS = List.of(
            new Recommendation("모둠 치즈", "치즈", REASON),
            new Recommendation("감자튀김", "튀김", REASON),
            new Recommendation("골뱅이무침", "해산물", REASON),
            new Recommendation("삼겹살", "고기", REASON),
            new Recommendation("나초", "스낵", REASON));

    private static final List<Recommendation> DRINKS = List.of(
            new Recommendation("소주", "소주", REASON),
            new Recommendation("맥주", "맥주", REASON),
            new Recommendation("막걸리", "전통주", REASON),
            new Recommendation("하이볼", "칵테일", REASON),
            new Recommendation("레드 와인", "와인", REASON));

    private final int maxResults;

    public StubAiPairingClient(int maxResults) {
        this.maxResults = maxResults;
    }

    @Override
    public Recommendations recommendFoodsForDrink(String drinkName) {
        return new Recommendations(null, limit(FOODS));
    }

    @Override
    public Recommendations recommendDrinksForFood(String foodName) {
        return new Recommendations(null, limit(DRINKS));
    }

    @Override
    public Recommendations recommendFoodsForCocktail(String cocktailName, List<String> ingredientNames) {
        return new Recommendations(null, limit(FOODS));
    }

    @Override
    public boolean isSample() {
        return true;
    }

    private List<Recommendation> limit(List<Recommendation> list) {
        return list.subList(0, Math.min(maxResults, list.size()));
    }
}
