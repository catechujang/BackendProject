package com.pairing.cocktail.service;

import com.pairing.ai.AiPairingClient;
import com.pairing.ai.AiPairingClient.Recommendation;
import com.pairing.ai.AiRateLimiter;
import com.pairing.cocktail.domain.Cocktail;
import com.pairing.cocktail.domain.CocktailPairing;
import com.pairing.cocktail.dto.CocktailFoodResponse;
import com.pairing.cocktail.repository.CocktailPairingRepository;
import com.pairing.cocktail.repository.CocktailRepository;
import com.pairing.global.exception.BusinessException;
import com.pairing.global.exception.ErrorCode;
import com.pairing.global.security.LoginUser;
import com.pairing.pairing.service.PairingSearchService;
import com.pairing.pairing.support.NameNormalizer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 칵테일 → 어울리는 안주 AI 추천 (docs/DECISIONS.md C1)
 *  - 한 번 추천받은 칵테일은 cocktail_pairing 에 저장해 두고 이후에는 AI 호출 없이 응답
 *  - AI 키가 없을 때의 샘플 응답은 저장하지 않음
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CocktailFoodService {

    private final CocktailRepository cocktailRepository;
    private final CocktailPairingRepository cocktailPairingRepository;
    private final CocktailFoodWriter writer;
    private final AiPairingClient aiClient;
    private final AiRateLimiter rateLimiter;

    public CocktailFoodResponse recommend(Long cocktailId, LoginUser loginUser, String clientIp) {
        Cocktail cocktail = cocktailRepository.findDetailById(cocktailId)
                .orElseThrow(() -> new BusinessException(ErrorCode.COCKTAIL_NOT_FOUND));

        List<CocktailPairing> saved = cocktailPairingRepository.findByCocktailIdWithFood(cocktailId);
        if (!saved.isEmpty()) {
            return new CocktailFoodResponse(cocktailId, cocktail.getName(), true, false, saved.stream()
                    .map(cp -> new CocktailFoodResponse.Food(cp.getFood().getName(), cp.getFood().getCategory(), cp.getReason()))
                    .toList());
        }

        rateLimiter.acquire(AiRateLimiter.keyOf(loginUser == null ? null : loginUser.userId(), clientIp));
        List<String> ingredientNames = cocktail.getIngredients().stream()
                .map(ci -> ci.getIngredient().getName()).toList();
        List<Recommendation> items = PairingSearchService.clean(
                aiClient.recommendFoodsForCocktail(cocktail.getName(), ingredientNames).items(),
                NameNormalizer.normalize(cocktail.getName()));

        if (aiClient.isSample() || items.isEmpty()) {
            return new CocktailFoodResponse(cocktailId, cocktail.getName(), false, aiClient.isSample(), items.stream()
                    .map(r -> new CocktailFoodResponse.Food(r.name(), r.category(), r.reason())).toList());
        }

        try {
            writer.save(cocktailId, items);
        } catch (DataIntegrityViolationException e) {
            // 같은 칵테일 추천이 동시에 들어와 먼저 저장된 경우 → 저장된 결과로 응답
            log.info("칵테일 안주 동시 저장 충돌 (cocktailId={})", cocktailId);
        }
        return new CocktailFoodResponse(cocktailId, cocktail.getName(), false, false,
                cocktailPairingRepository.findByCocktailIdWithFood(cocktailId).stream()
                        .map(cp -> new CocktailFoodResponse.Food(cp.getFood().getName(), cp.getFood().getCategory(), cp.getReason()))
                        .toList());
    }
}
