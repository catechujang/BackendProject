package com.pairing.pairing.dto;

import java.util.List;

/**
 * AI 페어링 검색 결과
 *
 * @param searchType DRINK (술로 안주 찾기) / FOOD (안주로 술 찾기)
 * @param keyword    정규화된 검색어 (예: " Soju " → "soju")
 * @param category   검색한 술/안주의 분류 (예: 소주, 고기) - 모르면 null
 * @param fromCache  true 면 저장된 결과로 응답 (AI 호출 없음)
 * @param sample     true 면 API 키가 없어 샘플 응답 (개발용)
 * @param pairings   추천 조합 (좋아요 많은 순). 술/안주가 아닌 검색어면 빈 목록
 */
public record PairingSearchResponse(
        String searchType,
        String keyword,
        String category,
        boolean fromCache,
        boolean sample,
        List<PairingResponse> pairings
) {
}
