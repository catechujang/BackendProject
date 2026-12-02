package com.pairing.cocktail.service;

import com.pairing.cocktail.dto.CocktailDetailResponse;
import com.pairing.cocktail.dto.CocktailListResponse;
import com.pairing.cocktail.dto.IngredientResponse;
import com.pairing.cocktail.repository.CocktailRepository;
import com.pairing.cocktail.repository.IngredientRepository;
import com.pairing.global.common.PageResponse;
import com.pairing.global.exception.BusinessException;
import com.pairing.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;

/** 칵테일 조회 (목록·상세·재료·보유 재료로 찾기) */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CocktailService {

    public static final int MAX_PAGE_SIZE = 50;
    public static final int MAX_SELECTED_INGREDIENTS = 50;

    private final CocktailRepository cocktailRepository;
    private final IngredientRepository ingredientRepository;

    /** 목록 (이름순) - keyword 가 있으면 이름 검색 */
    public PageResponse<CocktailListResponse> getList(String keyword, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by("name").ascending().and(Sort.by("id")));
        var cocktails = StringUtils.hasText(keyword)
                ? cocktailRepository.findByNameContainingIgnoreCase(keyword.strip(), pageable)
                : cocktailRepository.findAllBy(pageable);
        return PageResponse.of(cocktails, CocktailListResponse::from);
    }

    public CocktailDetailResponse getDetail(Long cocktailId) {
        return cocktailRepository.findDetailById(cocktailId)
                .map(CocktailDetailResponse::from)
                .orElseThrow(() -> new BusinessException(ErrorCode.COCKTAIL_NOT_FOUND));
    }

    /** 재료 목록 (이름순) - 보유 재료 선택 화면용 */
    public List<IngredientResponse> getIngredients(String keyword) {
        var ingredients = StringUtils.hasText(keyword)
                ? ingredientRepository.findByNameContainingIgnoreCaseOrderByNameAsc(keyword.strip())
                : ingredientRepository.findAllByOrderByNameAsc();
        return ingredients.stream().map(IngredientResponse::from).toList();
    }

    /** 고른 재료만으로 만들 수 있는 칵테일 (이름순, DECISIONS C5) */
    public List<CocktailListResponse> getMakeable(List<Long> ingredientIds) {
        if (ingredientIds == null || ingredientIds.isEmpty()) {
            return List.of();
        }
        LinkedHashSet<Long> ids = new LinkedHashSet<>(ingredientIds);
        ids.remove(null);
        if (ids.size() > MAX_SELECTED_INGREDIENTS) {
            throw new BusinessException(ErrorCode.TOO_MANY_INGREDIENTS);
        }
        return cocktailRepository.findMakeable(ids).stream()
                .sorted(Comparator.comparing(com.pairing.cocktail.domain.Cocktail::getName)
                        .thenComparing(com.pairing.cocktail.domain.Cocktail::getId))
                .map(CocktailListResponse::from)
                .toList();
    }
}
