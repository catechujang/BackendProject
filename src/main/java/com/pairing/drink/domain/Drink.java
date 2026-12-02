package com.pairing.drink.domain;

import com.pairing.global.common.BaseCreatedEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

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

    /**
     * AI 로 이 이름을 검색한 시간. null 이면 아직 AI 검색 전
     * → 값이 있으면 다음 검색부터는 AI 를 호출하지 않고 DB(pairing) 에서 바로 응답
     */
    @Column(name = "ai_searched_at")
    private LocalDateTime aiSearchedAt;

    @Builder
    private Drink(String name, String category, BigDecimal abv) {
        this.name = name;
        this.category = category;
        this.abv = abv;
    }

    public boolean isAiSearched() {
        return aiSearchedAt != null;
    }

    public void markAiSearched() {
        this.aiSearchedAt = LocalDateTime.now();
    }

    /** 이름만 있고 분류가 비어 있으면 채움 (사용자 태그로 먼저 등록된 뒤 AI 가 분류를 알려준 경우) */
    public void fillCategoryIfEmpty(String category) {
        if (this.category == null && category != null && !category.isBlank()) {
            this.category = category.length() > 30 ? category.substring(0, 30) : category;
        }
    }
}
