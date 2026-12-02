package com.pairing.pairing.service;

import com.pairing.ai.AiPairingClient.Recommendation;
import com.pairing.drink.domain.Drink;
import com.pairing.drink.repository.DrinkRepository;
import com.pairing.food.domain.Food;
import com.pairing.food.repository.FoodRepository;
import com.pairing.pairing.domain.Pairing;
import com.pairing.pairing.domain.PairingSource;
import com.pairing.pairing.repository.PairingRepository;
import com.pairing.pairing.support.NameNormalizer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 술·안주·조합 저장 담당.
 * AI 호출(수 초 걸림) 동안 DB 트랜잭션을 잡고 있지 않도록, 저장만 이 클래스의 짧은 트랜잭션으로 처리합니다.
 * 이름은 모두 NameNormalizer 로 정규화된 값이어야 합니다.
 */
@Component
@RequiredArgsConstructor
public class PairingWriter {

    private final DrinkRepository drinkRepository;
    private final FoodRepository foodRepository;
    private final PairingRepository pairingRepository;

    /**
     * 술 검색 결과 저장
     *
     * @param markSearched true 면 "AI 검색 완료" 표시 → 다음부터 같은 술은 AI 호출 없이 DB 응답
     */
    @Transactional
    public void saveFoodsForDrink(String drinkName, String drinkCategory, List<Recommendation> foods, boolean markSearched) {
        Drink drink = getOrCreateDrink(drinkName, drinkCategory);
        for (Recommendation rec : foods) {
            Food food = getOrCreateFood(rec.name(), rec.category());
            savePairing(drink, food, rec.reason());
        }
        if (markSearched) {
            drink.markAiSearched();
        }
    }

    /** 안주 검색 결과 저장 */
    @Transactional
    public void saveDrinksForFood(String foodName, String foodCategory, List<Recommendation> drinks, boolean markSearched) {
        Food food = getOrCreateFood(foodName, foodCategory);
        for (Recommendation rec : drinks) {
            Drink drink = getOrCreateDrink(rec.name(), rec.category());
            savePairing(drink, food, rec.reason());
        }
        if (markSearched) {
            food.markAiSearched();
        }
    }

    /**
     * 회원 게시 글의 술·안주 태그로 사용자 조합 등록 (docs/DECISIONS.md A8)
     * 이름이 규칙에 맞지 않거나 이미 있는 조합이면 아무것도 하지 않습니다.
     */
    @Transactional
    public void registerUserPairing(String rawDrinkName, String rawFoodName) {
        String drinkName = NameNormalizer.normalize(rawDrinkName);
        String foodName = NameNormalizer.normalize(rawFoodName);
        if (drinkName == null || foodName == null) {
            return;
        }
        Drink drink = getOrCreateDrink(drinkName, null);
        Food food = getOrCreateFood(foodName, null);
        if (!pairingRepository.existsByDrinkIdAndFoodId(drink.getId(), food.getId())) {
            pairingRepository.save(Pairing.builder()
                    .drink(drink).food(food).source(PairingSource.USER).build());
        }
    }

    @Transactional
    public Food getOrCreateFood(String name, String category) {
        Food food = foodRepository.findByName(name)
                .orElseGet(() -> foodRepository.save(Food.builder().name(name).category(truncate(category, 30)).build()));
        food.fillCategoryIfEmpty(category);
        return food;
    }

    private Drink getOrCreateDrink(String name, String category) {
        Drink drink = drinkRepository.findByName(name)
                .orElseGet(() -> drinkRepository.save(Drink.builder().name(name).category(truncate(category, 30)).build()));
        drink.fillCategoryIfEmpty(category);
        return drink;
    }

    /** 이미 있는 조합이면 비어 있던 이유만 채움 (사용자 조합의 출처는 USER 유지 - DECISIONS A9) */
    private void savePairing(Drink drink, Food food, String reason) {
        pairingRepository.findByDrinkIdAndFoodId(drink.getId(), food.getId())
                .ifPresentOrElse(
                        existing -> existing.fillReasonIfEmpty(reason),
                        () -> pairingRepository.save(Pairing.builder()
                                .drink(drink).food(food).source(PairingSource.AI).reason(reason).build()));
    }

    private static String truncate(String value, int max) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String v = value.strip();
        return v.length() > max ? v.substring(0, max) : v;
    }
}
