package com.pairing.pairing.domain;

import com.pairing.global.common.BaseCreatedEntity;
import com.pairing.user.domain.User;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 테이블: pairing_like (회원 1명은 조합 하나에 좋아요 1번) */
@Entity
@Table(name = "pairing_like",
        uniqueConstraints = @UniqueConstraint(name = "uk_pairing_like_user", columnNames = {"pairing_id", "user_id"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PairingLike extends BaseCreatedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "like_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pairing_id", nullable = false)
    private Pairing pairing;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    public PairingLike(Pairing pairing, User user) {
        this.pairing = pairing;
        this.user = user;
    }
}
