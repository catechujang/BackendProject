# 설계 결정 기록

기획서에 정해져 있지 않아 개발 중에 **임시로 정한 규칙**입니다.
회의에서 확인하고, 바꾸기로 하면 "바꿀 때 수정할 곳"을 참고하세요.

상태: 🟡 임시 결정 (회의 필요) · 🟢 확정

---

## 게시판 (1~2단계)

| # | 결정 | 이유 | 바꿀 때 수정할 곳 | 상태 |
|---|---|---|---|---|
| B1 | 비회원은 **회원이 쓰는 닉네임**으로 글을 쓸 수 없음 | 회원 사칭 방지 | `PostService.create` 의 `existsByNickname` 확인 | 🟡 |
| B2 | 추천·비추천은 1인 1회, **변경·취소 불가** | 단순한 규칙, 조작 방지 | `PostVoteService` | 🟡 |
| B3 | **본인 글에는 추천·비추천 불가** | 스스로 개념글 만들기 방지 | `PostVoteService` 의 `SELF_VOTE` | 🟡 |
| B4 | 개념글 기준: **추천 수 10** (비추천은 반영 안 함) | 기획서 "기준 이상 추천" | `Post.BEST_THRESHOLD` | 🟡 |
| B5 | 조회수는 새로고침할 때마다 증가 (중복 방지 없음) | 구현 단순화 | `PostService.getDetail` | 🟡 |
| B6 | 관리자가 해제한 개념글은 이후 추천이 늘어도 **다시 자동 등록되지 않음** (관리자가 직접 다시 등록 가능) | 관리자 결정 존중 | `PostRepository.increaseUpCountAndPromote` (추천 수가 기준값에 **도달하는 순간**에만 등록) | 🟡 |

## AI 페어링 (3~5단계)

| # | 결정 | 이유 | 바꿀 때 수정할 곳 | 상태 |
|---|---|---|---|---|
| A1 | AI 제공사: **Claude** (공식 Java SDK, 모델 `claude-opus-5-5`). OpenAI 선택 옵션은 제거 | 하나만 지원해 코드 단순화 | `ai/ClaudeAiPairingClient`, `application.yml` 의 `ai.model` | 🟡 |
| A2 | **API 키가 없으면 샘플 응답**(StubAiPairingClient)으로 동작 | 키 없이 프론트·백엔드 개발 가능, 테스트에서 비용 없음 | `ai/AiClientConfig` | 🟡 |
| A3 | **캐시 기준**: 술/안주 이름을 한 번 AI 로 검색하면 `drink/food.ai_searched_at` 에 기록 → 이후 같은 이름은 AI 호출 없이 DB 에서 응답 | 기획서 "같은 검색은 DB 에서 바로 응답" | `pairing/service/PairingSearchService` | 🟡 |
| A4 | **ERD 변경**: `drink`, `food` 테이블에 `ai_searched_at DATETIME NULL` 컬럼 추가 | A3 구현에 필요 | `db/schema.sql`, `Drink`, `Food` | 🟡 |
| A5 | **이름 정규화**: 앞뒤 공백 제거, 연속 공백 1칸, 영문 소문자. 한글·영문·숫자·공백·일부 기호만, 30자 이하. "삼겹살"과 "삼겹살 구이" 같은 **동의어는 구분**함 | 동의어 처리는 사전이 필요해 범위 밖 | `pairing/support/NameNormalizer` | 🟡 |
| A6 | 입력이 술/안주가 아니면(예: "자동차") AI 가 빈 결과를 주고 **DB 에 저장하지 않음** | 쓰레기 데이터 방지 | `PairingSearchService` | 🟡 |
| A7 | **AI 호출 제한**: 회원은 회원별, 비회원은 IP별 **1시간 30회** (DB 캐시 응답은 제한 없음). 서버 메모리 기준이라 재시작하면 초기화 | 비회원도 AI 호출 가능 → 비용 보호 | `ai.rate-per-hour`, `ai/AiRateLimiter` | 🟡 |
| A8 | **USER 조합**: **회원**이 게시 글에 술·안주 태그를 **둘 다** 달면 `pairing(source=USER)` 으로 자동 등록 (비회원 글은 등록 안 함) | 기획서 "사용자가 발견한 조합 공유", 비회원 스팸 방지 | `PostService.create` → `PairingWriter.registerUserPairing` | 🟡 |
| A9 | 같은 조합을 AI 가 나중에 추천하면 출처는 USER 로 유지하고 비어 있던 추천 이유만 채움 | 사용자가 먼저 발견한 조합 존중 | `PairingWriter` | 🟡 |
| A10 | 안전 정책으로 응답이 거절되면 서버 측에서 다른 모델로 재시도 (`ai.refusal-fallback`) | Claude API 권장 설정 | `ClaudeAiPairingClient` | 🟡 |
| A11 | 인기 랭킹: 전체 기간(좋아요 수) + 최근 7일(기간 내 좋아요 수) 두 가지 제공, 좋아요 0개 조합은 랭킹 제외 | 메인 화면 활용도 | `PairingQueryService` | 🟡 |
| A12 | `/api/main` 구성: 인기 조합 10개(전체) + 이번 주 인기 10개 + 최신 개념글 5개 + 최신 글 5개 | 기획서에 메인 구성 상세 없음 | `main/MainController` | 🟡 |
| A13 | 조합 좋아요는 **취소 가능** (게시 글 추천과 달리) | 기획서 "좋아요 등록/취소" | `PairingLikeService` | 🟡 |

## 칵테일 (6단계)

| # | 결정 | 이유 | 바꿀 때 수정할 곳 | 상태 |
|---|---|---|---|---|
| C1 | **ERD 변경**: 칵테일 AI 안주 추천 결과를 저장하는 `cocktail_pairing` 테이블 추가 | 기존 `pairing` 은 술(drink)-안주만 연결 가능 → 저장 안 하면 매번 AI 호출 | `db/schema.sql`, `CocktailPairing` | 🟡 |
| C2 | TheCocktailDB 데이터는 **관리자 API 로 적재** (`POST /api/admin/cocktails/import`), 이미 있는 칵테일(`external_id`)은 건너뜀 | 필요할 때 한 번 실행 | `CocktailImportService` | 🟡 |
| C3 | TheCocktailDB 는 **도수(ABV)를 제공하지 않아 비워 둠**, 재료 분류(type)도 비워 둠 → 관리자 화면에서 입력 | 원본 데이터 한계 | 관리자 칵테일 수정 API | 🟡 |
| C4 | 레시피·재료 이름은 **영문 그대로** 저장 (번역 안 함) | 번역 품질·비용 문제 | (번역하려면 적재 시 AI 번역 추가) | 🟡 |
| C5 | "만들 수 있는 칵테일" = 필요한 재료가 **전부** 선택한 재료 안에 있는 칵테일 | 기획서 "보유 재료로 만들 수 있는" | `CocktailRepository.findMakeableWith` | 🟡 |
| C6 | 로컬 실행 시 샘플 칵테일 3개 자동 생성 | 외부 API 없이 화면 개발 | `LocalDataInitializer` | 🟡 |
| C7 | 칵테일 AI 안주 추천: AI 키가 없을 때의 **샘플 응답은 저장하지 않음**, 칵테일 이름과 같은 추천은 제외 | 키를 넣은 뒤 진짜 추천으로 채워지도록 | `CocktailFoodService` | 🟡 |
| C8 | 적재 시 재료 이름은 **대소문자 무시**하고 같은 재료로 취급 ("Lime juice" = "Lime Juice"), 한 칵테일에 같은 재료가 두 번 나오면 첫 번째만 | MySQL 기본 정렬 규칙이 대소문자를 구분하지 않아 유니크 제약 충돌 | `CocktailImportWriter` | 🟡 |
| C9 | 칵테일 목록은 **이름순**, 이름 검색은 대소문자 무시 | 기획서에 정렬 기준 없음 | `CocktailService` | 🟡 |

## 관리자 (7단계)

| # | 결정 | 이유 | 바꿀 때 수정할 곳 | 상태 |
|---|---|---|---|---|
| M1 | 관리자는 **자기 자신의 권한 변경·정지 불가** | 마지막 관리자가 스스로 잠기는 사고 방지 | `AdminUserService` | 🟡 |
| M2 | 다른 칵테일에서 쓰는 재료는 삭제 불가 (409) | 데이터 무결성 | `AdminCocktailService` | 🟡 |
| M3 | 회원 탈퇴·회원 삭제 기능 없음 (정지로 대체) | 기획서에 없음, 글·댓글 처리 정책 필요 | - | 🟡 |
| M4 | 관리자는 **조합(pairing)도 삭제** 가능 (좋아요 기록 함께 삭제) | 잘못된 AI 추천·스팸 USER 조합 정리 | `AdminContentService.deletePairing` | 🟡 |
| M5 | 칵테일 수정 시 **재료 목록은 통째로 교체** (부분 수정 API 없음) | 관리자 화면 구현 단순화 | `AdminCocktailService.updateCocktail` | 🟡 |
| M6 | 관리자 글·댓글 삭제는 기존 API(`DELETE /api/posts/{id}`, `/api/comments/{id}`)와 관리자 전용 API(`/api/admin/...`) **둘 다 지원** | 관리자 화면·게시판 화면 어디서든 삭제 | `AdminContentController` | 🟡 |

## 배포 (8단계)

| # | 결정 | 이유 | 바꿀 때 수정할 곳 | 상태 |
|---|---|---|---|---|
| D1 | 운영 첫 관리자는 **회원가입 후 DB 에서 role 을 ADMIN 으로 변경** (관리자 가입 API 없음) | 관리자 가입 API 는 보안 위험 | `docs/TESTING.md` 6번 | 🟡 |
| D2 | AI 호출 제한·조회 기록은 **서버 메모리** 기준 (서버 1대 가정) | 별도 저장소(Redis) 없이 시작 | 서버를 여러 대로 늘리면 `AiRateLimiter` 를 Redis 로 | 🟡 |
