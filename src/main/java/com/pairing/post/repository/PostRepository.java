package com.pairing.post.repository;

import com.pairing.post.domain.Post;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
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

    /** 검색 - type: title / content / writer (회원 닉네임 또는 비회원 닉네임) */
    @Query(value = """
            select p from Post p left join fetch p.user u
            where (:type = 'title'   and p.title   like concat('%', :keyword, '%'))
               or (:type = 'content' and p.content like concat('%', :keyword, '%'))
               or (:type = 'writer'  and (u.nickname like concat('%', :keyword, '%')
                                          or p.guestName like concat('%', :keyword, '%')))
            """,
            countQuery = """
            select count(p) from Post p left join p.user u
            where (:type = 'title'   and p.title   like concat('%', :keyword, '%'))
               or (:type = 'content' and p.content like concat('%', :keyword, '%'))
               or (:type = 'writer'  and (u.nickname like concat('%', :keyword, '%')
                                          or p.guestName like concat('%', :keyword, '%')))
            """)
    Page<Post> search(@Param("type") String type, @Param("keyword") String keyword, Pageable pageable);
}
