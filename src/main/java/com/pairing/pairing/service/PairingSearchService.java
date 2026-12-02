package com.pairing.pairing.service;

import com.pairing.ai.AiPairingClient;
import com.pairing.ai.AiPairingClient.Recommendation;
import com.pairing.ai.AiPairingClient.Recommendations;
import com.pairing.ai.AiRateLimiter;
import com.pairing.drink.domain.Drink;
import com.pairing.drink.repository.DrinkRepository;
import com.pairing.food.domain.Food;
import com.pairing.food.repository.FoodRepository;
import com.pairing.global.exception.BusinessException;
import com.pairing.global.exception.ErrorCode;
import com.pairing.global.security.LoginUser;
import com.pairing.pairing.domain.Pairing;
import com.pairing.pairing.dto.PairingResponse;
import com.pairing.pairing.dto.PairingSearchResponse;
import com.pairing.pairing.repository.PairingLikeRepository;
import com.pairing.pairing.repository.PairingRepository;
import com.pairing.pairing.support.NameNormalizer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * AI 페어링 검색 (docs/DECISIONS.md A3~A7)
 *
 *  1. 검색어 정규화 (규칙에 안 맞으면 400)
 *  2. 이미 AI 로 검색한 이름이면 DB 에서 바로 응답 (AI 호출·호출 제한 없음)
 *  3. 아니면 호출 제한 확인 → AI 호출 → 결과 정리 → 저장 → DB 에서 다시 읽어 응답
 *
 * AI 호출은 수 초 걸리므로 이 클래스는 트랜잭션 없이 동작하고, 저장만 PairingWriter 의 짧은 트랜잭션으로 합니다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PairingSearchService {

    private static final int MAX_REASON_LENGTH = 1000;

    private final AiPairingClient aiClient;
    private final AiRateLimiter rateLimiter;
    private final PairingWriter writer;
    private final DrinkRepository drinkRepository;
    private final FoodRepository foodRepository;
    private final PairingRepository pairingRepository;
    private final PairingLikeRepository pairingLikeRepository;

    /** 술 → 어울리는 안주 */
    public PairingSearchResponse searchByDrink(String rawName, LoginUser loginUser, String clientIp) {
        String name = normalizeOrThrow(rawName);

        Optional<Drink> cached = drinkRepository.findByName(name);
        if (cached.isPresent() && cached.get().isAiSearched()) {
            return response("DRINK", name, cached.get().getCategory(), true,
                    pairingRepository.findByDrinkIdWithFood(cached.get().getId()), loginUser);
        }

        rateLimiter.acquire(AiRateLimiter.keyOf(userId(loginUser), clientIp));
        Recommendations recs = aiClient.recommendFoodsForDrink(name);
        List<Recommendation> items = clean(recs.items(), name);

        if (!items.isEmpty()) {
            saveWithRetry(() -> writer.saveFoodsForDrink(name, recs.subjectCategory(), items, !aiClient.isSample()));
        }
        Optional<Drink> drink = drinkRepository.findByName(name);
        return response("DRINK", name, drink.map(Drink::getCategory).orElse(null), false,
                drink.map(d -> pairingRepository.findByDrinkIdWithFood(d.getId())).orElse(List.of()), loginUser);
    }

    /** 안주 → 어울리는 술 */
    public PairingSearchResponse searchByFood(String rawName, LoginUser loginUser, String clientIp) {
        String name = normalizeOrThrow(rawName);

        Optional<Food> cached = foodRepository.findByName(name);
        if (cached.isPresent() && cached.get().isAiSearched()) {
            return response("FOOD", name, cached.get().getCategory(), true,
                    pairingRepository.findByFoodIdWithDrink(cached.get().getId()), loginUser);
        }

        rateLimiter.acquire(AiRateLimiter.keyOf(userId(loginUser), clientIp));
        Recommendations recs = aiClient.recommendDrinksForFood(name);
        List<Recommendation> items = clean(recs.items(), name);

        if (!items.isEmpty()) {
            saveWithRetry(() -> writer.saveDrinksForFood(name, recs.subjectCategory(), items, !aiClient.isSample()));
        }
        Optional<Food> food = foodRepository.findByName(name);
        return response("FOOD", name, food.map(Food::getCategory).orElse(null), false,
                food.map(f -> pairingRepository.findByFoodIdWithDrink(f.getId())).orElse(List.of()), loginUser);
    }

    /**
     * 조합 목록 → 응답 (로그인 회원이면 좋아요 여부 표시)
     */
    public List<PairingResponse> toResponses(List<Pairing> pairings, LoginUser loginUser) {
        Set<Long> liked = likedIds(pairings, loginUser);
        return pairings.stream().map(p -> PairingResponse.of(p, liked.contains(p.getId()))).toList();
    }

    // ===== 내부 =====

    private PairingSearchResponse response(String type, String keyword, String category, boolean fromCache,
                                           List<Pairing> pairings, LoginUser loginUser) {
        return new PairingSearchResponse(type, keyword, category, fromCache, aiClient.isSample() && !fromCache,
                toResponses(pairings, loginUser));
    }

    private Set<Long> likedIds(List<Pairing> pairings, LoginUser loginUser) {
        if (loginUser == null || pairings.isEmpty()) {
            return Set.of();
        }
        return pairingLikeRepository.findLikedPairingIds(loginUser.userId(),
                pairings.stream().map(Pairing::getId).toList());
    }

    /**
     * AI 응답 정리: 이름 정규화, 규칙에 안 맞는 이름·검색어와 같은 이름·중복 제거, 이유 길이 제한
     */
    public static List<Recommendation> clean(List<Recommendation> items, String keyword) {
        if (items == null) {
            return List.of();
        }
        Map<String, Recommendation> unique = new LinkedHashMap<>();
        for (Recommendation item : items) {
            if (item == null) continue;
            String name = NameNormalizer.normalize(item.name());
            if (name == null || name.equals(keyword) || unique.containsKey(name)) continue;
            String reason = item.reason() == null ? null : item.reason().strip();
            if (reason != null && reason.length() > MAX_REASON_LENGTH) {
                reason = reason.substring(0, MAX_REASON_LENGTH);
            }
            unique.put(name, new Recommendation(name, item.category(), reason));
        }
        return new ArrayList<>(unique.values());
    }

    /** 같은 검색어가 동시에 들어와 유니크 제약에 걸리면, 먼저 저장된 데이터를 기준으로 한 번 더 저장 */
    private void saveWithRetry(Runnable save) {
        try {
            save.run();
        } catch (DataIntegrityViolationException e) {
            log.info("동시 저장 충돌 - 재시도: {}", e.getMostSpecificCause().getMessage());
            save.run();
        }
    }

    private static String normalizeOrThrow(String raw) {
        String name = NameNormalizer.normalize(raw);
        if (name == null) {
            throw new BusinessException(ErrorCode.INVALID_PAIRING_QUERY);
        }
        return name;
    }

    private static Long userId(LoginUser loginUser) {
        return loginUser == null ? null : loginUser.userId();
    }
}
