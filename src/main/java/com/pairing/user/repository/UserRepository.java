package com.pairing.user.repository;

import com.pairing.user.domain.User;
import com.pairing.user.domain.UserStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByLoginId(String loginId);

    boolean existsByLoginId(String loginId);

    boolean existsByNickname(String nickname);

    /** 관리자 - 회원 목록 (아이디·닉네임 검색, 상태 필터) */
    @Query("""
            select u from User u
            where (:keyword is null or u.loginId like concat('%', :keyword, '%') or u.nickname like concat('%', :keyword, '%'))
              and (:status is null or u.status = :status)
            """)
    Page<User> searchForAdmin(@Param("keyword") String keyword, @Param("status") UserStatus status, Pageable pageable);
}
