package com.pairing.post.dto;

/** 비회원 글 삭제 / 비밀번호 확인 요청 body (회원 글이면 생략 가능) */
public record GuestPasswordRequest(String guestPassword) {
}
