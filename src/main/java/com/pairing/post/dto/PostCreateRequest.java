package com.pairing.post.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 게시 글 작성.
 * 비회원(토큰 없음)은 guestName, guestPassword 필수 / 회원은 두 값을 보내도 무시합니다.
 */
public record PostCreateRequest(
        @NotBlank @Size(max = 200, message = "200자 이하")
        String title,

        @NotBlank @Size(max = 10000, message = "10000자 이하")
        String content,

        /* 조합 태그 - 술 (선택) */
        @Size(max = 50, message = "50자 이하")
        String drinkName,

        /* 조합 태그 - 안주 (선택) */
        @Size(max = 50, message = "50자 이하")
        String foodName,

        @Size(min = 2, max = 30, message = "2~30자")
        String guestName,

        @Size(min = 4, max = 20, message = "4~20자")
        String guestPassword
) {
}
