package com.pairing.cocktail.domain;

import com.pairing.food.domain.Food;
import com.pairing.global.common.BaseCreatedEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 테이블: cocktail_pairing (칵테일별 AI 안주 추천 결과 저장)
 * 기획서 DB 설계에는 없던 테이블 - 같은 칵테일의 추천을 다시 요청하면 AI 호출 없이 이 테이블에서 응답합니다.
 */
@Entity
@Table(name = "cocktail_pairing",
        uniqueConstraints = @UniqueConstraint(name = "uk_cocktail_pairing", columnNames = {"cocktail_id", "food_id"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CocktailPairing extends BaseCreatedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "cp_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cocktail_id", nullable = false)
    private Cocktail cocktail;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "food_id", nullable = false)
    private Food food;

    @Column(columnDefinition = "text")
    private String reason;

    public CocktailPairing(Cocktail cocktail, Food food, String reason) {
        this.cocktail = cocktail;
        this.food = food;
        this.reason = reason;
    }
}
