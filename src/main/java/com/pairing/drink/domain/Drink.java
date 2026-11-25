package com.pairing.drink.domain;

import com.pairing.global.common.BaseCreatedEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/** 테이블: drink (술) */
@Entity
@Table(name = "drink")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Drink extends BaseCreatedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "drink_id")
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String name;

    /** 주종 (소주/맥주/와인/위스키/전통주 등) */
    @Column(length = 30)
    private String category;

    /** 도수(%) */
    @Column(precision = 4, scale = 1)
    private BigDecimal abv;

    @Builder
    private Drink(String name, String category, BigDecimal abv) {
        this.name = name;
        this.category = category;
        this.abv = abv;
    }
}
