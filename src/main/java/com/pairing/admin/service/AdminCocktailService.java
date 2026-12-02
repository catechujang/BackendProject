package com.pairing.admin.service;

import com.pairing.admin.dto.CocktailRequest;
import com.pairing.admin.dto.IngredientRequest;
import com.pairing.cocktail.domain.Cocktail;
import com.pairing.cocktail.domain.Ingredient;
import com.pairing.cocktail.dto.CocktailDetailResponse;
import com.pairing.cocktail.dto.IngredientResponse;
import com.pairing.cocktail.repository.CocktailPairingRepository;
import com.pairing.cocktail.repository.CocktailRepository;
import com.pairing.cocktail.repository.IngredientRepository;
import com.pairing.global.exception.BusinessException;
import com.pairing.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;

/** 관리자 - 칵테일·재료 CRUD */
@Service
@RequiredArgsConstructor
@Transactional
public class AdminCocktailService {

    private final CocktailRepository cocktailRepository;
    private final IngredientRepository ingredientRepository;
    private final CocktailPairingRepository cocktailPairingRepository;

    // ===== 칵테일 =====

    public CocktailDetailResponse createCocktail(CocktailRequest req) {
        Cocktail cocktail = Cocktail.builder()
                .name(req.name().strip()).abv(req.abv()).glass(blankToNull(req.glass()))
                .instructions(req.instructions()).imageUrl(blankToNull(req.imageUrl()))
                .build();
        addIngredients(cocktail, req);
        cocktailRepository.save(cocktail);
        return CocktailDetailResponse.from(cocktail);
    }

    /** 수정 - 재료 목록은 요청 내용으로 통째로 교체 */
    public CocktailDetailResponse updateCocktail(Long cocktailId, CocktailRequest req) {
        Cocktail cocktail = cocktailRepository.findDetailById(cocktailId)
                .orElseThrow(() -> new BusinessException(ErrorCode.COCKTAIL_NOT_FOUND));
        cocktail.update(req.name().strip(), req.abv(), blankToNull(req.glass()),
                req.instructions(), blankToNull(req.imageUrl()));
        cocktail.clearIngredients();
        cocktailRepository.flush();          // 기존 재료 행을 먼저 지워야 같은 재료를 다시 넣을 때 유니크 제약에 안 걸림
        addIngredients(cocktail, req);
        cocktailRepository.flush();
        return CocktailDetailResponse.from(cocktail);
    }

    /** 삭제 - 재료 연결(cascade)과 AI 안주 추천 결과도 함께 삭제 */
    public void deleteCocktail(Long cocktailId) {
        if (!cocktailRepository.existsById(cocktailId)) {
            throw new BusinessException(ErrorCode.COCKTAIL_NOT_FOUND);
        }
        cocktailPairingRepository.deleteByCocktailId(cocktailId);   // 실행 후 영속성 컨텍스트가 비워지므로 아래에서 다시 조회
        cocktailRepository.delete(cocktailRepository.findById(cocktailId).orElseThrow());
    }

    private void addIngredients(Cocktail cocktail, CocktailRequest req) {
        Set<Long> seen = new HashSet<>();
        for (CocktailRequest.Item item : req.ingredients()) {
            if (!seen.add(item.ingredientId())) {
                throw new BusinessException(ErrorCode.DUPLICATE_COCKTAIL_INGREDIENT);
            }
            Ingredient ingredient = ingredientRepository.findById(item.ingredientId())
                    .orElseThrow(() -> new BusinessException(ErrorCode.INGREDIENT_NOT_FOUND));
            cocktail.addIngredient(ingredient, blankToNull(item.amount()));
        }
    }

    // ===== 재료 =====

    public IngredientResponse createIngredient(IngredientRequest req) {
        String name = req.name().strip();
        ingredientRepository.findFirstByNameIgnoreCase(name).ifPresent(i -> {
            throw new BusinessException(ErrorCode.DUPLICATE_INGREDIENT);
        });
        return IngredientResponse.from(ingredientRepository.save(new Ingredient(name, blankToNull(req.type()))));
    }

    public IngredientResponse updateIngredient(Long ingredientId, IngredientRequest req) {
        Ingredient ingredient = ingredientRepository.findById(ingredientId)
                .orElseThrow(() -> new BusinessException(ErrorCode.INGREDIENT_NOT_FOUND));
        String name = req.name().strip();
        ingredientRepository.findFirstByNameIgnoreCase(name)
                .filter(other -> !other.getId().equals(ingredientId))
                .ifPresent(other -> {
                    throw new BusinessException(ErrorCode.DUPLICATE_INGREDIENT);
                });
        ingredient.update(name, blankToNull(req.type()));
        return IngredientResponse.from(ingredient);
    }

    /** 다른 칵테일에서 쓰는 재료는 삭제 불가 (DECISIONS M2) */
    public void deleteIngredient(Long ingredientId) {
        if (!ingredientRepository.existsById(ingredientId)) {
            throw new BusinessException(ErrorCode.INGREDIENT_NOT_FOUND);
        }
        if (cocktailRepository.isIngredientUsed(ingredientId)) {
            throw new BusinessException(ErrorCode.INGREDIENT_IN_USE);
        }
        ingredientRepository.deleteById(ingredientId);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
