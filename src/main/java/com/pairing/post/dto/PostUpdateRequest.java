package com.pairing.post.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 게시 글 수정. 비회원 글이면 guestPassword 필수 */
public record PostUpdateRequest(
        @NotBlank @Size(max = 200, message = "200자 이하")
        String title,

        @NotBlank @Size(max = 10000, message = "10000자 이하")
        String content,

        @Size(max = 50, message = "50자 이하")
        String drinkName,

        @Size(max = 50, message = "50자 이하")
        String foodName,

        String guestPassword
) {
}
