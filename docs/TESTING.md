# 테스트 방법

| 방법 | 필요한 것 | 시간 | 확인하는 것 |
|---|---|---|---|
| 1. 자동 테스트 | JDK (없으면 자동 다운로드) | 약 1분 | 89개 테스트 - 모든 API 규칙·예외 |
| 2. E2E 점검 스크립트 | 실행 중인 서버 + Python 3 | 약 10초 | 실제 서버·MySQL 에서 주요 기능 46개 |
| 3. Swagger 로 직접 | 실행 중인 서버 + 브라우저 | 자유 | 화면 개발 전 응답 모양 확인 |
| 4. 실제 Claude AI | Claude API 키 | 검색당 수 초 | 진짜 AI 추천 품질 |
| 5. TheCocktailDB 적재 | 인터넷 | 1~2분 | 실제 칵테일 데이터 |

---

## 1. 자동 테스트 (MySQL 없이)

```bash
./gradlew test          # Windows: gradlew.bat test
```

- H2 메모리 DB(MySQL 모드)로 실행 → MySQL·Docker 필요 없음
- AI 는 가짜(Mock)로 대체 → **AI 비용 없음**
- 결과 보고서: `build/reports/tests/test/index.html`

| 테스트 클래스 | 내용 |
|---|---|
| `post/PostApiTest` | 글 작성(회원·비회원)·수정·삭제·목록·검색·개념글·상세 |
| `post/PostVoteApiTest` | 추천·비추천 1인 1회, 본인 글 불가, 개념글 자동 등록 |
| `comment/CommentApiTest` | 댓글 작성·목록·삭제 권한 |
| `pairing/PairingSearchApiTest` | AI 검색 → 저장 → 두 번째는 DB 응답, 검색어 검증, USER 조합 |
| `pairing/PairingLikeApiTest` | 좋아요·취소, 전체/주간 랭킹, 마이 페이지, 메인 |
| `pairing/NameNormalizerTest` | 검색어 정규화 규칙 |
| `ai/ClaudeAiPairingClientTest` | Claude 요청 형식(모델·구조화 출력·대체 모델)·응답 처리 (가짜 서버) |
| `ai/AiRateLimiterTest` | AI 호출 제한 (1시간 단위) |
| `cocktail/CocktailApiTest` | 칵테일 목록·상세·재료·보유 재료로 찾기·AI 안주 추천 저장 |
| `cocktail/CocktailImportTest` | TheCocktailDB 적재 (가짜 응답), 중복·재료 대소문자 처리 |
| `cocktail/RestCocktailDbClientTest` | TheCocktailDB 응답 JSON 파싱 (가짜 서버) |
| `admin/*` | 회원 권한·정지, 개념글 해제 후 재등록 방지, 글·댓글·조합 삭제, 칵테일·재료 CRUD |

IntelliJ 에서는 `src/test/java` 폴더 우클릭 → `Run 'All Tests'`.

---

## 2. E2E 점검 스크립트 (실제 서버 + MySQL)

```bash
docker compose up -d                 # MySQL
./gradlew bootRun                    # 서버 (local 프로필: admin / admin1234 자동 생성)
python3 scripts/e2e_test.py          # 다른 터미널에서 (Windows: python scripts\e2e_test.py)
```

- 회원가입 → 글·댓글·추천 → 개념글 → AI 검색 → 좋아요·랭킹 → 칵테일 관리 → 회원 정지까지 46개 항목을 실제 HTTP 로 확인
- 매번 다른 아이디·이름을 쓰므로 **여러 번 실행해도 됨** (점검용 회원·글이 DB 에 남음)
- 다른 서버 점검: `python3 scripts/e2e_test.py http://서버주소:8080`
  관리자 계정이 admin/admin1234 가 아니면 `E2E_ADMIN_LOGIN_ID`, `E2E_ADMIN_PASSWORD` 환경 변수 지정

---

## 3. Swagger 로 직접 호출

1. 서버 실행 후 http://localhost:8080/swagger-ui.html
2. `인증` → `POST /api/auth/login` → `{"loginId":"user1","password":"user1234"}` 실행 → 응답의 `accessToken` 복사
3. 오른쪽 위 **Authorize** → 토큰 붙여넣기 (앞에 `Bearer` 없이)
4. 원하는 API 실행. 관리자 API 는 `admin / admin1234` 로 로그인한 토큰 사용

추천 순서:

| 순서 | API | 확인 |
|---|---|---|
| 1 | `POST /api/posts` (술 `소주`, 안주 `삼겹살` 태그) | 201, 글 번호 |
| 2 | `GET /api/pairings/search?drink=소주` | 위 글의 소주-삼겹살이 `source: USER` 로 나옴 |
| 3 | 같은 검색 한 번 더 | 키가 있으면 `fromCache: true` (키가 없으면 샘플이라 매번 false) |
| 4 | `POST /api/pairings/{id}/likes` → `GET /api/pairings/ranking` | 랭킹에 나옴 |
| 5 | `GET /api/main` | 인기 조합·최신 글 |
| 6 | `GET /api/cocktails` → `/api/ingredients` → `/api/cocktails/makeable?ingredientIds=1,2,3` | 로컬 샘플 칵테일 3개 |

---

## 4. 실제 Claude AI 로 확인

1. https://console.anthropic.com 에서 API 키 발급
2. 프로젝트 루트에 `.env` 파일 (`.env.example` 복사) → `AI_API_KEY=발급받은키`
3. 서버 재시작 → 로그에 `AI 페어링: Claude API 사용` 확인
4. `GET /api/pairings/search?drink=막걸리` → 몇 초 뒤 응답, `sample: false`
5. 같은 검색 다시 → 즉시 응답, `fromCache: true` (AI 비용 없음)
6. `GET /api/pairings/search?drink=자동차` → 빈 결과 (술이 아니면 저장 안 함)

> 키 없이 실행한 검색 결과(샘플)는 "AI 검색 완료"로 표시되지 않으므로, 키를 넣은 뒤 같은 이름을 검색하면 진짜 AI 결과로 채워집니다.

AI 호출은 회원별/IP별 **1시간 30회** 제한 (`application.yml` 의 `ai.rate-per-hour`). 넘으면 429 (C008).

---

## 5. TheCocktailDB 칵테일 적재

관리자 토큰으로:

```bash
curl -X POST "localhost:8080/api/admin/cocktails/import?letters=abc" -H "Authorization: Bearer {관리자 토큰}"
```

- `letters` 를 비우면 a~z, 0~9 전체 (1~2분, 약 400개 이상)
- 응답 `{"fetched":..,"created":..,"skipped":..,"failedLetters":[..]}` - 실패한 글자만 다시 실행하면 됨
- 이미 있는 칵테일은 건너뛰므로 여러 번 실행해도 중복 저장 안 됨
- 도수(abv)·재료 분류(type)는 TheCocktailDB 에 없어서 비어 있음 → 관리자 API 로 입력

---

## 6. 배포(prod) 점검

```bash
# 1) 빈 DB 에 테이블 생성 (최초 1회)
mysql -u root -p pairing_db < src/main/resources/db/schema.sql

# 2) 빌드 → 실행
./gradlew bootJar
SPRING_PROFILES_ACTIVE=prod DB_URL=... DB_USERNAME=... DB_PASSWORD=... JWT_SECRET=... AI_API_KEY=... \
  java -jar build/libs/pairing-backend-0.0.1-SNAPSHOT.jar
```

- prod 는 `ddl-auto: validate` → 엔티티와 테이블이 다르면 **서버가 시작되지 않음** (테이블 변경 실수 방지)
- prod 는 Swagger 비활성, 테스트 계정·샘플 칵테일 자동 생성 안 함
- 첫 관리자 만들기: 회원가입 후 DB 에서 `UPDATE users SET role = 'ADMIN' WHERE login_id = '아이디';`
- Nginx 등 프록시 뒤에서 실행하면 `X-Forwarded-For` 의 실제 사용자 IP 를 사용 (비회원 AI 호출 제한·글 작성 IP)
