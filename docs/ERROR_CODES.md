# 에러 코드

모든 실패 응답 형식: `{"success": false, "data": null, "error": {"code": "P001", "message": "..."}}`

프론트는 **HTTP 상태 + `error.code`** 로 분기하고, `message` 는 그대로 사용자에게 보여 줘도 됩니다.

> 이 표는 `ErrorCode.java` 에서 만들었습니다. 코드를 추가하면 함께 수정하세요.

## C - 공통

| 코드 | HTTP | 이름 | 메시지 |
|---|---|---|---|
| C001 | 400 | `INVALID_INPUT` | 입력값이 올바르지 않습니다. |
| C002 | 401 | `UNAUTHORIZED` | 로그인이 필요합니다. |
| C003 | 403 | `FORBIDDEN` | 권한이 없습니다. |
| C004 | 404 | `NOT_FOUND` | 요청한 리소스를 찾을 수 없습니다. |
| C005 | 405 | `METHOD_NOT_ALLOWED` | 지원하지 않는 HTTP 메서드입니다. |
| C006 | 415 | `UNSUPPORTED_MEDIA_TYPE` | 지원하지 않는 Content-Type 입니다. (application/json 사용) |
| C007 | 409 | `DUPLICATE_RESOURCE` | 이미 처리된 요청입니다. |
| C008 | 429 | `TOO_MANY_REQUESTS` | 요청이 너무 많습니다. 잠시 후 다시 시도해 주세요. |
| C999 | 500 | `INTERNAL_ERROR` | 서버 오류가 발생했습니다. |

## U - 회원·인증

| 코드 | HTTP | 이름 | 메시지 |
|---|---|---|---|
| U001 | 409 | `DUPLICATE_LOGIN_ID` | 이미 사용 중인 아이디입니다. |
| U002 | 409 | `DUPLICATE_NICKNAME` | 이미 사용 중인 닉네임입니다. |
| U003 | 401 | `LOGIN_FAILED` | 아이디 또는 비밀번호가 일치하지 않습니다. |
| U004 | 403 | `BANNED_USER` | 이용이 정지된 회원입니다. |
| U005 | 404 | `USER_NOT_FOUND` | 회원을 찾을 수 없습니다. |
| U006 | 401 | `INVALID_TOKEN` | 유효하지 않은 토큰입니다. |

## A - AI 페어링·좋아요

| 코드 | HTTP | 이름 | 메시지 |
|---|---|---|---|
| A001 | 502 | `AI_API_ERROR` | AI 추천 서버 호출에 실패했습니다. |
| A002 | 404 | `PAIRING_NOT_FOUND` | 조합을 찾을 수 없습니다. |
| A003 | 409 | `ALREADY_LIKED` | 이미 좋아요한 조합입니다. |
| A004 | 400 | `INVALID_PAIRING_QUERY` | 술 또는 안주 이름을 확인해 주세요. (한글·영문·숫자 30자 이하) |
| A005 | 400 | `PAIRING_QUERY_REQUIRED` | drink 또는 food 중 하나만 입력해 주세요. |
| A006 | 404 | `NOT_LIKED` | 좋아요하지 않은 조합입니다. |
| A007 | 400 | `INVALID_RANKING_PERIOD` | 랭킹 기간은 all 또는 week 만 가능합니다. |

## P - 게시판

| 코드 | HTTP | 이름 | 메시지 |
|---|---|---|---|
| P001 | 404 | `POST_NOT_FOUND` | 게시 글을 찾을 수 없습니다. |
| P002 | 403 | `GUEST_PASSWORD_MISMATCH` | 비밀번호가 일치하지 않습니다. |
| P003 | 403 | `NOT_POST_WRITER` | 작성자만 수정/삭제할 수 있습니다. |
| P004 | 409 | `ALREADY_VOTED` | 이미 추천/비추천한 글입니다. |
| P005 | 404 | `COMMENT_NOT_FOUND` | 댓글을 찾을 수 없습니다. |
| P006 | 400 | `GUEST_INFO_REQUIRED` | 비회원은 닉네임과 비밀번호를 입력해야 합니다. |
| P007 | 409 | `GUEST_NAME_TAKEN` | 회원이 사용 중인 닉네임은 비회원 닉네임으로 쓸 수 없습니다. |
| P008 | 400 | `INVALID_SEARCH_TYPE` | 검색 조건은 title, content, writer 중 하나여야 합니다. |
| P009 | 400 | `SELF_VOTE` | 본인 글은 추천/비추천할 수 없습니다. |
| P010 | 403 | `NOT_COMMENT_WRITER` | 작성자만 댓글을 삭제할 수 있습니다. |

## K - 칵테일

| 코드 | HTTP | 이름 | 메시지 |
|---|---|---|---|
| K001 | 404 | `COCKTAIL_NOT_FOUND` | 칵테일을 찾을 수 없습니다. |
| K002 | 404 | `INGREDIENT_NOT_FOUND` | 재료를 찾을 수 없습니다. |
| K003 | 400 | `TOO_MANY_INGREDIENTS` | 재료는 최대 50개까지 선택할 수 있습니다. |
| K004 | 502 | `COCKTAIL_DB_ERROR` | TheCocktailDB 호출에 실패했습니다. |
| K005 | 409 | `DUPLICATE_INGREDIENT` | 이미 있는 재료 이름입니다. |
| K006 | 409 | `INGREDIENT_IN_USE` | 칵테일에서 사용 중인 재료는 삭제할 수 없습니다. |
| K007 | 400 | `DUPLICATE_COCKTAIL_INGREDIENT` | 한 칵테일에 같은 재료를 두 번 넣을 수 없습니다. |

## M - 관리자

| 코드 | HTTP | 이름 | 메시지 |
|---|---|---|---|
| M001 | 400 | `CANNOT_CHANGE_SELF` | 본인의 권한이나 상태는 변경할 수 없습니다. |

## 자주 쓰는 처리

| 상황 | 프론트 처리 |
|---|---|
| 401 (C002, U006) | 토큰 없음·만료 → 로그인 화면으로 (토큰 유효 시간 1시간) |
| 403 U004 | 정지된 회원 → 토큰 삭제 후 안내 |
| 429 C008 | AI 호출 한도 초과 (1시간 30회) → "잠시 후 다시 시도" 안내 |
| 502 A001 | AI 서버 오류 → 재시도 버튼 |
| 400 C001 | 입력값 오류 → `message` 에 어떤 필드가 잘못됐는지 포함 |
