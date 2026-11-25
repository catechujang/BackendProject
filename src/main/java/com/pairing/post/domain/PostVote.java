package com.pairing.post.domain;

import com.pairing.global.common.BaseCreatedEntity;
import com.pairing.user.domain.User;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 테이블: post_vote (회원 1명은 글 하나에 추천/비추천 중 1번만) */
@Entity
@Table(name = "post_vote",
        uniqueConstraints = @UniqueConstraint(name = "uk_post_vote_user", columnNames = {"post_id", "user_id"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PostVote extends BaseCreatedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "vote_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "post_id", nullable = false)
    private Post post;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "vote_type", nullable = false)
    private VoteType voteType;

    public PostVote(Post post, User user, VoteType voteType) {
        this.post = post;
        this.user = user;
        this.voteType = voteType;
    }
}
