package com.pairing.cocktail.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 테이블: ingredient (칵테일 재료) */
@Entity
@Table(name = "ingredient")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Ingredient {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ingredient_id")
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    /** 분류 (베이스 술/음료 등) */
    @Column(length = 30)
    private String type;

    public Ingredient(String name, String type) {
        this.name = name;
        this.type = type;
    }

    public void update(String name, String type) {
        this.name = name;
        this.type = type;
    }
}
