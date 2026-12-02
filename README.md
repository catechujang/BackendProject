# 🍶 술안주 페어링 - Backend

Java 17 · Spring Boot 3.3 · Spring Security(JWT) · Spring Data JPA · MySQL 8

## 1. 실행 방법

```bash
# 1) MySQL 실행 (Docker 필요)
docker compose up -d

# 2) 서버 실행 (local 프로필) - Gradle Wrapper 포함, JDK 17 이 없으면 자동으로 내려받음
./gradlew bootRun          # Windows: gradlew.bat bootRun
```

- 비밀 값(JWT_SECRET, AI_API_KEY)은 `.env.example` 을 복사해 프로젝트 루트에 `.env` 로 만들면 자동으로 읽습니다. (`.env` 는 git 에 올리지 않음)
- 배포(prod): DB 에 `src/main/resources/db/schema.sql` 을 최초 1회 실행한 뒤 `SPRING_PROFILES_ACTIVE=prod` 로 실행 (prod 는 `ddl-auto: validate` 라 테이블을 만들지 않음)

- IntelliJ: `File > Open` → 이 폴더 선택 → Gradle 프로젝트로 열기 → `PairingApplication` 실행
- Lombok 사용 시 `Settings > Build > Compiler > Annotation Processors > Enable` 체크
- Swagger: http://localhost:8080/swagger-ui.html
- 로컬 테스트 계정 (자동 생성): `admin / admin1234`, `user1 / user1234`
- 로컬은 `ddl-auto: update` 라서 **엔티티 기준으로 테이블이 자동 생성**됩니다.

### 동작 확인

```bash
# 로그인
curl -X POST localhost:8080/api/auth/login -H "Content-Type: application/json" \
     -d '{"loginId":"user1","password":"user1234"}'

# 내 정보 (위에서 받은 accessToken 사용)
curl localhost:8080/api/users/me -H "Authorization: Bearer {accessToken}"
```

## 2. 패키지 구조

```
com.pairing
├── global
│   ├── common      ApiResponse(공통 응답), BaseCreatedEntity, Y/N 컨버터
│   ├── config      Security, CORS, JPA Auditing, Swagger, 로컬 더미 데이터
│   ├── exception   ErrorCode, BusinessException, GlobalExceptionHandler
│   └── security    JWT 발급/검증, 인증 필터, 401/403 응답
├── auth            회원가입, 로그인              ✅ 구현됨
├── user            User 엔티티, 마이 페이지       ✅ 내 정보 조회
├── drink / food    술, 안주 엔티티
├── pairing         조합, 좋아요, 랭킹             ✅ AI 검색·좋아요·랭킹
├── main            메인 화면                      ✅
├── ai              Claude 연동, 샘플 응답, 호출 제한 ✅
├── post / comment  게시판, 추천·비추천, 댓글   ✅ 게시 글·댓글·추천
├── cocktail        칵테일, 재료, AI 안주 추천, TheCocktailDB 적재 ✅
└── admin           관리자 (회원·게시판·조합·칵테일) ✅
```

각 도메인은 `domain`(엔티티) / `repository` / `service` / `controller` / `dto` 로 나눕니다.

## 3. 공통 규칙 (프론트와 공유)

**응답 형식**
```json
{ "success": true,  "data": { ... }, "error": null }
{ "success": false, "data": null,    "error": { "code": "U003", "message": "아이디 또는 비밀번호가 일치하지 않습니다." } }
```

**목록 응답 (페이징 공통)**: `data` 가 아래 형태 (`page` 는 0부터)
```json
{ "content": [ ... ], "page": 0, "size": 20, "totalElements": 35, "totalPages": 2, "last": false }
```
에러 코드 전체 목록 → `global/exception/ErrorCode.java`

**인증**: 로그인 응답의 `accessToken` 을 `Authorization: Bearer {token}` 헤더로 전송 (유효기간 1시간)

| 상황 | HTTP | code | 프론트 처리 |
|---|---|---|---|
| 토큰 없이 회원 전용 API 호출 | 401 | `C002` | 로그인 페이지로 이동 |
| 토큰 만료·위조 | 401 | `U006` | 저장된 토큰 삭제 후 재로그인 |
| 정지된 회원 (토큰이 남아 있어도 즉시 차단) | 403 | `U004` | 토큰 삭제, 정지 안내 |
| 권한 부족 (일반 회원이 관리자 API) | 403 | `C003` | 안내 메시지 |
| 잘못된 HTTP 메서드 / Content-Type | 405 / 415 | `C005` / `C006` | 개발 중 확인용 |
| 중복 요청 (DB 유니크 제약) | 409 | `C007` | 안내 메시지 |

- 권한(role)·정지 여부는 토큰이 아니라 **매 요청마다 DB 값**으로 확인합니다 → 관리자가 권한 변경·정지하면 즉시 반영

**CORS**: `http://localhost:5173` (Vite), `http://localhost:3000` (CRA) 허용. 바꾸려면 `application.yml` 의 `cors.allowed-origins` (쉼표로 구분)

**비회원 공개 API 추가 시**: `SecurityConfig` 에 `permitAll` 을 추가해야 합니다. 등록되지 않은 URL 은 기본적으로 로그인이 필요합니다.

## 4. API 설계안 (권한은 SecurityConfig 에 반영됨)

| 기능 | Method | URL | 권한 |
|---|---|---|---|
| 회원가입 / 로그인 | POST | `/api/auth/signup`, `/api/auth/login` | 전체 ✅ |
| 아이디·닉네임 중복 확인 | GET | `/api/auth/check-login-id`, `/check-nickname` | 전체 ✅ |
| 내 정보 | GET | `/api/users/me` | 회원 ✅ |
| 내가 쓴 글 | GET | `/api/users/me/posts?page=0&size=20` | 회원 ✅ |
| 내가 좋아요한 조합 | GET | `/api/users/me/likes?page=0&size=20` | 회원 ✅ |
| 메인 화면 (인기 조합·이번 주 인기·개념글·최신 글) | GET | `/api/main` | 전체 ✅ |
| 조합 상세 | GET | `/api/pairings/{id}` | 전체 ✅ |
| AI 페어링 검색 | GET | `/api/pairings/search?drink=소주` 또는 `?food=삼겹살` | 전체 ✅ (AI 호출은 1시간 30회 제한) |
| 인기 조합 랭킹 | GET | `/api/pairings/ranking?period=all\|week&size=10` | 전체 ✅ |
| 조합 좋아요 / 취소 | POST / DELETE | `/api/pairings/{id}/likes` | 회원 ✅ |
| 게시 글 목록 (전체·개념글·검색) | GET | `/api/posts?best=true&type=title&keyword=..&page=0&size=20` | 전체 ✅ |
| 게시 글 상세 (조회수 +1) | GET | `/api/posts/{id}` | 전체 ✅ |
| 게시 글 작성 / 수정 / 삭제 | POST / PUT / DELETE | `/api/posts`, `/api/posts/{id}` | 전체 (비회원은 비밀번호, 관리자는 모든 글 삭제) ✅ |
| 비회원 글 비밀번호 확인 | POST | `/api/posts/{id}/verify-password` | 전체 ✅ |
| 댓글 목록 / 작성 | GET / POST | `/api/posts/{id}/comments` | 목록 전체, 작성 회원 ✅ |
| 댓글 삭제 (본인·관리자) | DELETE | `/api/comments/{id}` | 회원 ✅ |
| 추천 / 비추천 (1인 1회, 본인 글 불가) | POST | `/api/posts/{id}/votes` (`{"type":"UP"}`) | 회원 ✅ |
| 칵테일 목록 / 상세 | GET | `/api/cocktails?keyword=&page=0&size=20`, `/api/cocktails/{id}` | 전체 ✅ |
| 보유 재료로 칵테일 찾기 | GET | `/api/cocktails/makeable?ingredientIds=1,2,3` | 전체 ✅ |
| 재료 목록 | GET | `/api/ingredients?keyword=` | 전체 ✅ |
| 칵테일 AI 안주 추천 | GET | `/api/cocktails/{id}/food-recommendations` | 전체 ✅ (AI 호출 제한 공유) |
| TheCocktailDB 적재 | POST | `/api/admin/cocktails/import?letters=abc` | 관리자 ✅ |
| 관리자 - 회원 목록 (검색·상태 필터) | GET | `/api/admin/users?keyword=&status=BANNED&page=0` | 관리자 ✅ |
| 관리자 - 권한 변경 / 정지·해제 | PATCH | `/api/admin/users/{id}/role` (`{"role":"ADMIN"}`), `/api/admin/users/{id}/status` (`{"status":"BANNED"}`) | 관리자 ✅ |
| 관리자 - 개념글 등록·해제 | PATCH | `/api/admin/posts/{id}/best` (`{"best":false}`) | 관리자 ✅ |
| 관리자 - 글·댓글·조합 삭제 | DELETE | `/api/admin/posts/{id}`, `/api/admin/comments/{id}`, `/api/admin/pairings/{id}` | 관리자 ✅ |
| 관리자 - 칵테일 등록·수정·삭제 | POST / PUT / DELETE | `/api/admin/cocktails`, `/api/admin/cocktails/{id}` | 관리자 ✅ |
| 관리자 - 재료 등록·수정·삭제 | POST / PUT / DELETE | `/api/admin/ingredients`, `/api/admin/ingredients/{id}` | 관리자 ✅ |

## 5. 기획서 DB 설계에서 추가한 것

- 테이블 정의는 `src/main/resources/db/schema.sql` (팀 ERD SQL 의 컬럼·타입·DEFAULT·COMMENT 기준)
  - 로컬 DB 를 이전 버전으로 이미 만들었다면 `is_best` 타입이 다를 수 있으므로 DB 를 지우고 다시 실행하세요:
    `docker compose down -v && docker compose up -d`

- 유니크 제약: `pairing(drink_id, food_id)`, `pairing_like(pairing_id, user_id)`, `post_vote(post_id, user_id)`, `cocktail_ingredient(cocktail_id, ingredient_id)`, `cocktail.external_id`
  → 중복 좋아요·중복 추천, 같은 조합 중복 저장을 DB 차원에서도 막습니다.
- 인덱스: `post(is_best, post_id)` 개념글 목록, `comment(post_id)`
- 개념글 기준: `Post.BEST_THRESHOLD = 10` (추천 수 10 이상이면 자동 등록, 팀에서 조정)
- 추천·비추천 규칙: 회원 1명당 글 하나에 1번 (변경·취소 불가), 본인 글 불가. 응답에 최신 추천 수와 `becameBest`(이번에 개념글이 됐는지) 포함
- 게시 글 상세 응답의 `myVote` (UP / DOWN / null) 로 이미 누른 버튼 표시
- 카운트(조회수·추천·비추천·좋아요)는 동시 요청에도 값이 유실되지 않도록 DB 에서 직접 +1 하는 쿼리 제공
  → `PostRepository.increaseViewCount / increaseUpCountAndPromote / increaseDownCount`, `PairingRepository.increaseLikeCount`
- 보유 재료 검색은 `CocktailRepository.findMakeable(ids)` 사용 (재료를 안 골랐을 때 SQL 오류 방지)
- `updated_at` 은 글을 수정했을 때만 채워집니다 (처음 작성 시 null → "수정됨" 표시에 활용)
- 서버 시간대는 `Asia/Seoul` 로 고정 (배포 서버가 UTC 여도 시간이 9시간 어긋나지 않음)

## 6. 작업 로드맵

> 기획서에 없어 임시로 정한 규칙은 [`docs/DECISIONS.md`](docs/DECISIONS.md) 에 모아 두었습니다. 회의 때 확인하세요.

각 단계마다 **API 구현 → 통합 테스트(`src/test`) → README API 표 ✅ 표시** 순서로 진행합니다.

| 단계 | 작업 | 상태 |
|---|---|---|
| 0 | 기반 세팅 (인증·권한·공통 응답/예외·엔티티·설정) | ✅ |
| 1 | **게시판 - 게시 글**: 회원/비회원 작성·수정·삭제, 비회원 비밀번호 확인, 목록·개념글·검색, 상세(조회수), 마이 페이지 내가 쓴 글 | ✅ |
| 2 | **게시판 - 댓글·추천**: 댓글 목록·작성·삭제, 추천·비추천(1인 1회), 개념글 자동 등록 | ✅ |
| 3 | **AI 페어링 - 결정 사항**: 캐시 기준(`ai_searched_at`), 이름 정규화, USER 조합, AI 제공사(Claude) → [`docs/DECISIONS.md`](docs/DECISIONS.md) | ✅ |
| 4 | **AI 페어링 - 구현**: `AiPairingClient` 구현체(프롬프트·JSON 파싱·타임아웃), PairingService(DB 먼저 → 없으면 AI → 저장), 검색 API, 비회원 호출 제한(rate limit) | ✅ |
| 5 | **좋아요·랭킹·메인**: 좋아요 등록/취소, 인기 조합 랭킹, 마이 페이지 좋아요한 조합, `/api/main` | ✅ |
| 6 | **칵테일**: TheCocktailDB 초기 적재, 목록·상세·재료 목록, 보유 재료로 찾기, AI 안주 추천(+ 결과 저장 테이블) | ✅ |
| 7 | **관리자**: 회원 목록·권한 변경·정지, 게시 글·댓글 삭제, 개념글 해제, 칵테일·재료 CRUD | ✅ |
| 8 | **마무리**: 프론트 연동 문서([에러 코드](docs/ERROR_CODES.md)), E2E 점검 스크립트, prod 프로필·schema.sql 검증 | ✅ |

## 7. 테스트

자세한 방법은 [`docs/TESTING.md`](docs/TESTING.md)

```bash
./gradlew test                    # 자동 테스트 89개 - MySQL 없이 H2 메모리 DB, AI 는 가짜로 대체
python3 scripts/e2e_test.py       # 서버 실행 중에 실제 HTTP 로 주요 기능 46개 점검
```

- API 통합 테스트는 `support/ApiTestSupport` 를 상속 → `mockMvc`, `createUser()`, `bearer(user)` 사용
- 테스트 클래스·중첩 클래스 이름은 영문 (한글은 OS 에 따라 컴파일 오류) / 메서드 이름은 한글 가능

## 8. 프론트 연동 메모

> 자세한 내용은 [`docs/FRONTEND_GUIDE.md`](docs/FRONTEND_GUIDE.md)

- 모든 응답: `{ success, data, error: { code, message } }` → 에러 코드 표: [`docs/ERROR_CODES.md`](docs/ERROR_CODES.md)
- 로그인 응답의 `accessToken` 을 `Authorization: Bearer {토큰}` 헤더로 전송 (유효 1시간, 만료 시 401 → 다시 로그인)
- 목록 API 페이지 번호는 **0부터**, `size` 최대 50. 응답: `content, page, size, totalElements, totalPages, last`
- 로그인하지 않아도 되는 화면에서도 토큰이 있으면 보내 주세요 → `liked`(좋아요 여부), `mine`(내 글), `myVote` 가 채워짐
- AI 검색은 처음 검색하는 이름이면 **수 초** 걸림 → 로딩 표시. `fromCache: true` 면 저장된 결과
- `sample: true` 면 서버에 AI 키가 없어 샘플 데이터 (개발용)
- CORS 허용 주소: `application.yml` 의 `cors.allowed-origins` (기본 localhost:5173, 3000). 배포 시 프론트 주소 추가

## 9. 문서

| 문서 | 내용 |
|---|---|
| [`docs/FRONTEND_GUIDE.md`](docs/FRONTEND_GUIDE.md) | **프론트 연동 가이드** (토큰·응답 형식·화면별 주의점) |
| [`docs/DECISIONS.md`](docs/DECISIONS.md) | 기획서에 없어 **임시로 정한 규칙** (회의에서 확인 필요) |
| [`docs/TESTING.md`](docs/TESTING.md) | 테스트·AI 키·칵테일 적재·배포 점검 방법 |
| [`docs/ERROR_CODES.md`](docs/ERROR_CODES.md) | 에러 코드 전체 목록 |
| Swagger (로컬 실행 중) | http://localhost:8080/swagger-ui.html - 모든 API 요청·응답 형식 |
