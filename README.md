# 🍶 술안주 페어링 - Backend

Java 17 · Spring Boot 3.3 · Spring Security(JWT) · Spring Data JPA · MySQL 8

## 1. 실행 방법

```bash
# 1) MySQL 실행 (Docker 필요)
docker compose up -d

# 2) Gradle Wrapper 생성 (최초 1회 - gradle 이 설치되어 있거나 IntelliJ 사용 시 생략 가능)
gradle wrapper --gradle-version 8.10.2

# 3) 서버 실행 (local 프로필)
./gradlew bootRun
```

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
├── pairing         조합, 좋아요, 랭킹
├── ai              AI 추천 클라이언트 인터페이스
├── post / comment  게시판, 추천·비추천, 댓글
├── cocktail        칵테일, 재료, 칵테일-재료
└── admin           (예정) 관리자 기능
```

각 도메인은 `domain`(엔티티) / `repository` / `service` / `controller` / `dto` 로 나눕니다.

## 3. 공통 규칙 (프론트와 공유)

**응답 형식**
```json
{ "success": true,  "data": { ... }, "error": null }
{ "success": false, "data": null,    "error": { "code": "U003", "message": "아이디 또는 비밀번호가 일치하지 않습니다." } }
```
에러 코드 전체 목록 → `global/exception/ErrorCode.java`

**인증**: 로그인 응답의 `accessToken` 을 `Authorization: Bearer {token}` 헤더로 전송 (유효기간 1시간)

**CORS**: `http://localhost:5173` (Vite 기본 포트) 허용. 바꾸려면 `application.yml` 의 `cors.allowed-origins`

## 4. API 설계안 (권한은 SecurityConfig 에 반영됨)

| 기능 | Method | URL | 권한 |
|---|---|---|---|
| 회원가입 / 로그인 | POST | `/api/auth/signup`, `/api/auth/login` | 전체 ✅ |
| 아이디·닉네임 중복 확인 | GET | `/api/auth/check-login-id`, `/check-nickname` | 전체 ✅ |
| 내 정보 | GET | `/api/users/me` | 회원 ✅ |
| 내가 쓴 글 / 좋아요한 조합 | GET | `/api/users/me/posts`, `/api/users/me/likes` | 회원 |
| AI 페어링 검색 | GET | `/api/pairings/search?drink=소주` 또는 `?food=삼겹살` | 전체 |
| 인기 조합 랭킹 | GET | `/api/pairings/ranking?size=10` | 전체 |
| 조합 좋아요 / 취소 | POST / DELETE | `/api/pairings/{id}/likes` | 회원 |
| 게시 글 목록 (전체·개념글·검색) | GET | `/api/posts?best=true&type=title&keyword=..&page=0` | 전체 |
| 게시 글 상세 | GET | `/api/posts/{id}` | 전체 |
| 게시 글 작성 / 수정 / 삭제 | POST / PUT / DELETE | `/api/posts`, `/api/posts/{id}` | 전체 (비회원은 비밀번호) |
| 댓글 목록 / 작성 | GET / POST | `/api/posts/{id}/comments` | 목록 전체, 작성 회원 |
| 댓글 삭제 | DELETE | `/api/comments/{id}` | 회원 |
| 추천 / 비추천 | POST | `/api/posts/{id}/votes` (`{"type":"UP"}`) | 회원 |
| 칵테일 목록 / 상세 | GET | `/api/cocktails`, `/api/cocktails/{id}` | 전체 |
| 보유 재료로 칵테일 찾기 | GET | `/api/cocktails/makeable?ingredientIds=1,2,3` | 전체 |
| 재료 목록 | GET | `/api/ingredients` | 전체 |
| 칵테일 AI 안주 추천 | GET | `/api/cocktails/{id}/food-recommendations` | 전체 |
| 관리자 (회원·게시판·칵테일) | * | `/api/admin/**` | 관리자 |

## 5. 기획서 DB 설계에서 추가한 것

- 유니크 제약: `pairing(drink_id, food_id)`, `pairing_like(pairing_id, user_id)`, `post_vote(post_id, user_id)`, `cocktail_ingredient(cocktail_id, ingredient_id)`, `cocktail.external_id`
  → 중복 좋아요·중복 추천, 같은 조합 중복 저장을 DB 차원에서도 막습니다.
- 인덱스: `post(is_best, post_id)` 개념글 목록, `comment(post_id)`
- 개념글 기준: `Post.BEST_THRESHOLD = 10` (추천 수 10 이상이면 자동 등록, 팀에서 조정)

## 6. 다음 할 일 (추천 순서)

1. [ ] 실행 확인: 회원가입 → 로그인 → `/api/users/me`
2. [ ] **게시판**: PostService (회원/비회원 작성·수정·삭제, 비회원 비밀번호 BCrypt 확인, 조회수, 검색)
3. [ ] 댓글, 추천·비추천 (중복 방지, 개념글 자동 등록)
4. [ ] **AI 페어링**: `AiPairingClient` 구현체 (Claude 또는 OpenAI) → PairingService (DB 먼저 조회, 없으면 AI 호출 후 저장)
5. [ ] 좋아요, 인기 랭킹
6. [ ] 칵테일: TheCocktailDB 초기 적재, 목록·상세·재료 검색, AI 안주 추천
7. [ ] 마이 페이지 (내가 쓴 글, 좋아요한 조합)
8. [ ] 관리자: 회원 권한 변경·정지, 게시 글·댓글 삭제, 개념글 해제, 칵테일·재료 CRUD
9. [ ] 서비스 테스트, 배포
