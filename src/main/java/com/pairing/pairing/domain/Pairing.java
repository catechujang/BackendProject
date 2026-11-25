package com.pairing.pairing.domain;

import com.pairing.drink.domain.Drink;
import com.pairing.food.domain.Food;
import com.pairing.global.common.BaseCreatedEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 테이블: pairing (술-안주 조합)
 * AI 검색 결과를 저장해 두고, 같은 검색이 오면 AI 호출 없이 이 테이블에서 응답합니다.
 * (drink_id, food_id) 는 한 쌍당 하나만 존재하도록 유니크 제약을 걸었습니다.
 */
@Entity
@Table(name = "pairing",
        uniqueConstraints = @UniqueConstraint(name = "uk_pairing_drink_food", columnNames = {"drink_id", "food_id"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Pairing extends BaseCreatedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "pairing_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "drink_id", nullable = false)
    private Drink drink;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "food_id", nullable = false)
    private Food food;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PairingSource source;

    @Column(columnDefinition = "text")
    private String reason;

    /** 랭킹 조회용 캐시 값. pairing_like 를 추가/삭제할 때 함께 변경 */
    @Column(name = "like_count", nullable = false)
    private int likeCount;

    @Builder
    private Pairing(Drink drink, Food food, PairingSource source, String reason) {
        this.drink = drink;
        this.food = food;
        this.source = source == null ? PairingSource.AI : source;
        this.reason = reason;
        this.likeCount = 0;
    }

    // 동시에 좋아요가 몰리면 값이 꼬일 수 있으므로,
    // 실제 구현에서는 PairingRepository 의 벌크 업데이트 쿼리(increaseLikeCount) 사용을 권장
    public void increaseLike() {
        this.likeCount++;
    }

    public void decreaseLike() {
        if (this.likeCount > 0) this.likeCount--;
    }
}
