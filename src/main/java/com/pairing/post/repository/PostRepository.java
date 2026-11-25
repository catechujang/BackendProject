package com.pairing.post.repository;

import com.pairing.post.domain.Post;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PostRepository extends JpaRepository<Post, Long> {

    @EntityGraph(attributePaths = "user")
    Page<Post> findAllBy(Pageable pageable);

    /** 개념글 목록 */
    @EntityGraph(attributePaths = "user")
    Page<Post> findByBestTrue(Pageable pageable);

    /** 마이 페이지 - 내가 쓴 글 */
    Page<Post> findByUserId(Long userId, Pageable pageable);

    /**
     * 검색 - type: title / content / writer (회원 닉네임 또는 비회원 닉네임)
     * bestOnly = true 이면 개념글 안에서만 검색
     */
    @Query(value = """
            select p from Post p left join fetch p.user u
            where (:bestOnly = false or p.best = true)
              and ((:type = 'title'   and p.title   like concat('%', :keyword, '%'))
                or (:type = 'content' and p.content like concat('%', :keyword, '%'))
                or (:type = 'writer'  and (u.nickname like concat('%', :keyword, '%')
                                           or p.guestName like concat('%', :keyword, '%'))))
            """,
            countQuery = """
            select count(p) from Post p left join p.user u
            where (:bestOnly = false or p.best = true)
              and ((:type = 'title'   and p.title   like concat('%', :keyword, '%'))
                or (:type = 'content' and p.content like concat('%', :keyword, '%'))
                or (:type = 'writer'  and (u.nickname like concat('%', :keyword, '%')
                                           or p.guestName like concat('%', :keyword, '%'))))
            """)
    Page<Post> search(@Param("type") String type, @Param("keyword") String keyword,
                      @Param("bestOnly") boolean bestOnly, Pageable pageable);

    // ===== 카운트 증가 (동시 요청에도 값이 꼬이지 않도록 DB 에서 직접 +1) =====

    @Modifying(clearAutomatically = true)
    @Query("update Post p set p.viewCount = p.viewCount + 1 where p.id = :id")
    void increaseViewCount(@Param("id") Long id);

    @Modifying(clearAutomatically = true)
    @Query("update Post p set p.upCount = p.upCount + 1 where p.id = :id")
    void increaseUpCount(@Param("id") Long id);

    @Modifying(clearAutomatically = true)
    @Query("update Post p set p.downCount = p.downCount + 1 where p.id = :id")
    void increaseDownCount(@Param("id") Long id);

    /** 추천 수가 기준 이상이면 개념글로 등록. 반환값: 변경된 행 수 (1 이면 이번에 개념글이 됨) */
    @Modifying(clearAutomatically = true)
    @Query("update Post p set p.best = true where p.id = :id and p.best = false and p.upCount >= :threshold")
    int markBestIfReached(@Param("id") Long id, @Param("threshold") int threshold);
}
