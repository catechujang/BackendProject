package com.pairing.admin.service;

import com.pairing.admin.dto.AdminUserResponse;
import com.pairing.global.common.PageResponse;
import com.pairing.global.exception.BusinessException;
import com.pairing.global.exception.ErrorCode;
import com.pairing.user.domain.Role;
import com.pairing.user.domain.User;
import com.pairing.user.domain.UserStatus;
import com.pairing.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 관리자 - 회원 관리
 * 권한·상태 변경은 다음 요청부터 바로 적용됩니다. (JWT 필터가 요청마다 DB 에서 권한·정지 여부를 다시 읽음)
 */
@Service
@RequiredArgsConstructor
public class AdminUserService {

    private static final int MAX_PAGE_SIZE = 50;

    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public PageResponse<AdminUserResponse> getUsers(String keyword, UserStatus status, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "id"));
        String kw = StringUtils.hasText(keyword) ? keyword.strip() : null;
        return PageResponse.of(userRepository.searchForAdmin(kw, status, pageable), AdminUserResponse::from);
    }

    @Transactional
    public AdminUserResponse changeRole(Long targetId, Role role, Long adminId) {
        User user = getOther(targetId, adminId);
        user.changeRole(role);
        return AdminUserResponse.from(user);
    }

    @Transactional
    public AdminUserResponse changeStatus(Long targetId, UserStatus status, Long adminId) {
        User user = getOther(targetId, adminId);
        if (status == UserStatus.BANNED) {
            user.ban();
        } else {
            user.unban();
        }
        return AdminUserResponse.from(user);
    }

    /** 본인 권한·상태는 바꿀 수 없음 (마지막 관리자가 스스로 잠기는 사고 방지 - DECISIONS M1) */
    private User getOther(Long targetId, Long adminId) {
        if (targetId.equals(adminId)) {
            throw new BusinessException(ErrorCode.CANNOT_CHANGE_SELF);
        }
        return userRepository.findById(targetId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
    }
}
