package com.pairing.global.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

/**
 * 에러 코드 모음. 프론트와 공유하는 값이므로 추가/변경 시 API 명세서에도 반영하세요.
 */
@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // 공통
    INVALID_INPUT(HttpStatus.BAD_REQUEST, "C001", "입력값이 올바르지 않습니다."),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "C002", "로그인이 필요합니다."),
    FORBIDDEN(HttpStatus.FORBIDDEN, "C003", "권한이 없습니다."),
    NOT_FOUND(HttpStatus.NOT_FOUND, "C004", "요청한 리소스를 찾을 수 없습니다."),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "C005", "지원하지 않는 HTTP 메서드입니다."),
    UNSUPPORTED_MEDIA_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "C006", "지원하지 않는 Content-Type 입니다. (application/json 사용)"),
    DUPLICATE_RESOURCE(HttpStatus.CONFLICT, "C007", "이미 처리된 요청입니다."),
    TOO_MANY_REQUESTS(HttpStatus.TOO_MANY_REQUESTS, "C008", "요청이 너무 많습니다. 잠시 후 다시 시도해 주세요."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "C999", "서버 오류가 발생했습니다."),

    // 회원/인증
    DUPLICATE_LOGIN_ID(HttpStatus.CONFLICT, "U001", "이미 사용 중인 아이디입니다."),
    DUPLICATE_NICKNAME(HttpStatus.CONFLICT, "U002", "이미 사용 중인 닉네임입니다."),
    LOGIN_FAILED(HttpStatus.UNAUTHORIZED, "U003", "아이디 또는 비밀번호가 일치하지 않습니다."),
    BANNED_USER(HttpStatus.FORBIDDEN, "U004", "이용이 정지된 회원입니다."),
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "U005", "회원을 찾을 수 없습니다."),
    INVALID_TOKEN(HttpStatus.UNAUTHORIZED, "U006", "유효하지 않은 토큰입니다."),

    // AI 페어링
    AI_API_ERROR(HttpStatus.BAD_GATEWAY, "A001", "AI 추천 서버 호출에 실패했습니다."),
    PAIRING_NOT_FOUND(HttpStatus.NOT_FOUND, "A002", "조합을 찾을 수 없습니다."),
    ALREADY_LIKED(HttpStatus.CONFLICT, "A003", "이미 좋아요한 조합입니다."),
    INVALID_PAIRING_QUERY(HttpStatus.BAD_REQUEST, "A004", "술 또는 안주 이름을 확인해 주세요. (한글·영문·숫자 30자 이하)"),
    PAIRING_QUERY_REQUIRED(HttpStatus.BAD_REQUEST, "A005", "drink 또는 food 중 하나만 입력해 주세요."),
    NOT_LIKED(HttpStatus.NOT_FOUND, "A006", "좋아요하지 않은 조합입니다."),
    INVALID_RANKING_PERIOD(HttpStatus.BAD_REQUEST, "A007", "랭킹 기간은 all 또는 week 만 가능합니다."),

    // 게시판
    POST_NOT_FOUND(HttpStatus.NOT_FOUND, "P001", "게시 글을 찾을 수 없습니다."),
    GUEST_PASSWORD_MISMATCH(HttpStatus.FORBIDDEN, "P002", "비밀번호가 일치하지 않습니다."),
    NOT_POST_WRITER(HttpStatus.FORBIDDEN, "P003", "작성자만 수정/삭제할 수 있습니다."),
    ALREADY_VOTED(HttpStatus.CONFLICT, "P004", "이미 추천/비추천한 글입니다."),
    COMMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "P005", "댓글을 찾을 수 없습니다."),
    GUEST_INFO_REQUIRED(HttpStatus.BAD_REQUEST, "P006", "비회원은 닉네임과 비밀번호를 입력해야 합니다."),
    GUEST_NAME_TAKEN(HttpStatus.CONFLICT, "P007", "회원이 사용 중인 닉네임은 비회원 닉네임으로 쓸 수 없습니다."),
    INVALID_SEARCH_TYPE(HttpStatus.BAD_REQUEST, "P008", "검색 조건은 title, content, writer 중 하나여야 합니다."),
    SELF_VOTE(HttpStatus.BAD_REQUEST, "P009", "본인 글은 추천/비추천할 수 없습니다."),
    NOT_COMMENT_WRITER(HttpStatus.FORBIDDEN, "P010", "작성자만 댓글을 삭제할 수 있습니다."),

    // 칵테일
    COCKTAIL_NOT_FOUND(HttpStatus.NOT_FOUND, "K001", "칵테일을 찾을 수 없습니다."),
    INGREDIENT_NOT_FOUND(HttpStatus.NOT_FOUND, "K002", "재료를 찾을 수 없습니다."),
    TOO_MANY_INGREDIENTS(HttpStatus.BAD_REQUEST, "K003", "재료는 최대 50개까지 선택할 수 있습니다."),
    COCKTAIL_DB_ERROR(HttpStatus.BAD_GATEWAY, "K004", "TheCocktailDB 호출에 실패했습니다."),
    DUPLICATE_INGREDIENT(HttpStatus.CONFLICT, "K005", "이미 있는 재료 이름입니다."),
    INGREDIENT_IN_USE(HttpStatus.CONFLICT, "K006", "칵테일에서 사용 중인 재료는 삭제할 수 없습니다."),
    DUPLICATE_COCKTAIL_INGREDIENT(HttpStatus.BAD_REQUEST, "K007", "한 칵테일에 같은 재료를 두 번 넣을 수 없습니다."),

    // ===== 관리자 =====
    CANNOT_CHANGE_SELF(HttpStatus.BAD_REQUEST, "M001", "본인의 권한이나 상태는 변경할 수 없습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
