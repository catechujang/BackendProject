package com.pairing.post.repository;

import com.pairing.post.domain.PostVote;
import com.pairing.post.domain.VoteType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PostVoteRepository extends JpaRepository<PostVote, Long> {

    boolean existsByPostIdAndUserId(Long postId, Long userId);

    /** 상세 화면 - 내가 이 글에 누른 추천/비추천 (없으면 null) */
    @Query("select v.voteType from PostVote v where v.post.id = :postId and v.user.id = :userId")
    VoteType findVoteType(@Param("postId") Long postId, @Param("userId") Long userId);

    /** 게시 글 삭제 시 추천 기록 먼저 삭제 */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from PostVote v where v.post.id = :postId")
    void deleteAllByPostId(@Param("postId") Long postId);
}
