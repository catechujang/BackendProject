package com.pairing.food.domain;

import com.pairing.global.common.BaseCreatedEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 테이블: food (안주) */
@Entity
@Table(name = "food")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Food extends BaseCreatedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "food_id")
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String name;

    /** 분류 (고기/해산물/치즈/튀김/국물 등) */
    @Column(length = 30)
    private String category;

    @Builder
    private Food(String name, String category) {
        this.name = name;
        this.category = category;
    }
}
