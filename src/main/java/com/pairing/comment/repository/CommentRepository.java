package com.pairing.comment.repository;

import com.pairing.comment.domain.Comment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface CommentRepository extends JpaRepository<Comment, Long> {

    @EntityGraph(attributePaths = "user")
    List<Comment> findByPostIdOrderByIdAsc(Long postId);

    /** 게시 글 목록의 댓글 수 - 글 목록 한 페이지 분량을 쿼리 1번으로 집계 */
    @Query("select c.post.id as postId, count(c) as count from Comment c where c.post.id in :postIds group by c.post.id")
    List<PostCommentCount> countByPostIds(@Param("postIds") Collection<Long> postIds);

    interface PostCommentCount {
        Long getPostId();

        long getCount();
    }

    /** 게시 글 삭제 시 댓글 먼저 삭제 */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from Comment c where c.post.id = :postId")
    void deleteAllByPostId(@Param("postId") Long postId);
}
