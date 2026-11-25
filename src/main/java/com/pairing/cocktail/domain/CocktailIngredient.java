package com.pairing.cocktail.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 테이블: cocktail_ingredient (칵테일-재료 N:M 연결 + 용량) */
@Entity
@Table(name = "cocktail_ingredient",
        uniqueConstraints = @UniqueConstraint(name = "uk_cocktail_ingredient",
                columnNames = {"cocktail_id", "ingredient_id"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CocktailIngredient {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ci_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cocktail_id", nullable = false)
    private Cocktail cocktail;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ingredient_id", nullable = false)
    private Ingredient ingredient;

    /** 용량 (예: 45ml) */
    @Column(length = 50)
    private String amount;

    CocktailIngredient(Cocktail cocktail, Ingredient ingredient, String amount) {
        this.cocktail = cocktail;
        this.ingredient = ingredient;
        this.amount = amount;
    }
}
