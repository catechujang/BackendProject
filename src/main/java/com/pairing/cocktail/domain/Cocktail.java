package com.pairing.cocktail.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** 테이블: cocktail (TheCocktailDB 에서 초기 데이터 적재) */
@Entity
@Table(name = "cocktail")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Cocktail {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "cocktail_id")
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(precision = 4, scale = 1)
    private BigDecimal abv;

    @Column(length = 50)
    private String glass;

    @Column(nullable = false, columnDefinition = "text")
    private String instructions;

    @Column(name = "image_url")
    private String imageUrl;

    /** TheCocktailDB 원본 ID (중복 적재 방지) */
    @Column(name = "external_id", length = 20, unique = true)
    private String externalId;

    @OneToMany(mappedBy = "cocktail", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CocktailIngredient> ingredients = new ArrayList<>();

    @Builder
    private Cocktail(String name, BigDecimal abv, String glass, String instructions,
                     String imageUrl, String externalId) {
        this.name = name;
        this.abv = abv;
        this.glass = glass;
        this.instructions = instructions;
        this.imageUrl = imageUrl;
        this.externalId = externalId;
    }

    public void addIngredient(Ingredient ingredient, String amount) {
        this.ingredients.add(new CocktailIngredient(this, ingredient, amount));
    }

    /** 관리자 - 수정 */
    public void update(String name, BigDecimal abv, String glass, String instructions, String imageUrl) {
        this.name = name;
        this.abv = abv;
        this.glass = glass;
        this.instructions = instructions;
        this.imageUrl = imageUrl;
    }

    public void clearIngredients() {
        this.ingredients.clear();
    }
}
