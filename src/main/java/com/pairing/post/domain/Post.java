package com.pairing.post.domain;

import com.pairing.global.common.BaseCreatedEntity;
import com.pairing.global.common.BooleanToYNConverter;
import com.pairing.user.domain.User;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.LastModifiedDate;

import java.time.LocalDateTime;

/**
 * 테이블: post (조합 게시판)
 * 회원 글: user 가 있음 / 비회원 글: user 가 null, guestName + guestPassword(BCrypt) 사용
 */
@Entity
@Table(name = "post", indexes = {
        @Index(name = "idx_post_best", columnList = "is_best, post_id"),
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Post extends BaseCreatedEntity {

    /** 개념글 등록 기준 추천 수 - 팀에서 정한 값으로 바꾸세요 */
    public static final int BEST_THRESHOLD = 10;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "post_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "guest_name", length = 30)
    private String guestName;

    @Column(name = "guest_password", length = 100)
    private String guestPassword;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, columnDefinition = "text")
    private String content;

    @Column(name = "drink_name", length = 50)
    private String drinkName;

    @Column(name = "food_name", length = 50)
    private String foodName;

    @Column(name = "view_count", nullable = false)
    private int viewCount;

    @Column(name = "up_count", nullable = false)
    private int upCount;

    @Column(name = "down_count", nullable = false)
    private int downCount;

    @Convert(converter = BooleanToYNConverter.class)
    @Column(name = "is_best", nullable = false, length = 1)
    private boolean best;

    @Column(name = "writer_ip", length = 45)
    private String writerIp;

    @LastModifiedDate
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    private Post(User user, String guestName, String guestPassword, String title, String content,
                 String drinkName, String foodName, String writerIp) {
        this.user = user;
        this.guestName = guestName;
        this.guestPassword = guestPassword;
        this.title = title;
        this.content = content;
        this.drinkName = drinkName;
        this.foodName = foodName;
        this.writerIp = writerIp;
    }

    public static Post ofMember(User user, String title, String content,
                                String drinkName, String foodName, String writerIp) {
        return new Post(user, null, null, title, content, drinkName, foodName, writerIp);
    }

    /** encodedPassword 는 반드시 PasswordEncoder 로 암호화한 값 */
    public static Post ofGuest(String guestName, String encodedPassword, String title, String content,
                               String drinkName, String foodName, String writerIp) {
        return new Post(null, guestName, encodedPassword, title, content, drinkName, foodName, writerIp);
    }

    public boolean isGuestPost() {
        return user == null;
    }

    public boolean isWrittenBy(Long userId) {
        return user != null && user.getId().equals(userId);
    }

    public void update(String title, String content, String drinkName, String foodName) {
        this.title = title;
        this.content = content;
        this.drinkName = drinkName;
        this.foodName = foodName;
    }

    // 아래 increaseView / voteUp / voteDown 은 엔티티 값을 바꾸는 방식이라 동시 요청 시 카운트가 유실될 수 있습니다.
    // 서비스에서는 PostRepository 의 increaseViewCount / increaseUpCount / markBestIfReached 사용을 권장합니다.
    public void increaseView() {
        this.viewCount++;
    }

    public void voteUp() {
        this.upCount++;
        if (!best && upCount >= BEST_THRESHOLD) {
            this.best = true;
        }
    }

    public void voteDown() {
        this.downCount++;
    }

    /** 관리자 - 개념글 해제 */
    public void unmarkBest() {
        this.best = false;
    }
}
