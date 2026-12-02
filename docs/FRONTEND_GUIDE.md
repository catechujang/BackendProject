# 프론트엔드 연동 가이드

백엔드와 연결할 때 꼭 알아야 할 규칙과 **실수하기 쉬운 부분**을 정리했습니다.

- API 요청·응답 형식 전체: Swagger (로컬 실행 후 http://localhost:8080/swagger-ui.html)
- 에러 코드 전체: [`ERROR_CODES.md`](ERROR_CODES.md)
- 기획서에 없어 임시로 정한 규칙: [`DECISIONS.md`](DECISIONS.md)

> ⚠️ 표시는 실제로 버그가 나기 쉬운 부분입니다.

---

## 1. 로컬에서 백엔드 띄우기

```bash
docker compose up -d     # MySQL
./gradlew bootRun        # 서버 → http://localhost:8080
```

| 항목 | 값 |
|---|---|
| 테스트 계정 (자동 생성) | 관리자 `admin / admin1234`, 회원 `user1 / user1234` |
| 샘플 데이터 | 칵테일 3개 (Mojito, Margarita, Gin Tonic) + 재료 |
| AI | 키가 없으면 **샘플 응답**으로 동작 (응답의 `sample: true`) → 화면 개발에는 지장 없음 |
| Swagger | http://localhost:8080/swagger-ui.html (배포 서버에서는 꺼져 있음) |

## 2. CORS / 주소

- 허용된 프론트 주소: `http://localhost:5173` (Vite), `http://localhost:3000` (CRA)
  → 다른 포트를 쓰면 백엔드 `application.yml` 의 `cors.allowed-origins` 에 추가 요청
- 토큰은 **헤더로 보내므로 쿠키·`withCredentials` 불필요**
- 개발 서버 프록시를 쓰면 CORS 를 신경 쓰지 않아도 됩니다 (권장):

```js
// vite.config.js
export default {
  server: { proxy: { '/api': 'http://localhost:8080' } }
}
```

- 배포 시 프론트 도메인을 백엔드 담당에게 알려 주세요 (CORS 에 추가해야 함)

## 3. 공통 응답 형식

```jsonc
// 성공
{ "success": true,  "data": { ... }, "error": null }
// 실패
{ "success": false, "data": null, "error": { "code": "P001", "message": "게시 글을 찾을 수 없습니다." } }
```

- 실제 값은 항상 `response.data.data` (axios 기준) 안에 있습니다. 공통 인스턴스에서 한 번 풀어 주세요.
- 반환할 값이 없는 API(수정·삭제 등)는 `data: null`
- 생성 API 는 **201** (`POST /api/posts`, 댓글 작성, 회원가입, 관리자 칵테일·재료 등록) → `status === 200` 으로 성공을 판단하지 말고 `2xx` 또는 `success` 로 판단 ⚠️
- 글 작성(`POST /api/posts`)과 회원가입의 `data` 는 **생성된 번호(숫자)** 입니다 (객체 아님) ⚠️
- 에러 메시지(`error.message`)는 사용자에게 그대로 보여 줘도 되는 한국어 문장입니다
  - 입력값 오류(C001)는 `"title: 200자 이하, content: 공백일 수 없습니다"` 처럼 **필드 이름이 앞에 붙어** 옵니다

```js
// axios 공통 처리 예시
api.interceptors.response.use(
  (res) => res.data.data,
  (err) => {
    const { status } = err.response ?? {};
    const code = err.response?.data?.error?.code;
    const message = err.response?.data?.error?.message ?? '서버에 연결할 수 없습니다.';
    if (status === 401) { /* 토큰 삭제 → 로그인 화면 */ }
    if (code === 'U004') { /* 정지된 회원 → 토큰 삭제 + 안내 */ }
    return Promise.reject({ status, code, message });
  }
);
```

## 4. 로그인·토큰 ⚠️

```jsonc
// POST /api/auth/login  { "loginId": "user1", "password": "user1234" }
{ "accessToken": "eyJ...", "tokenType": "Bearer", "expiresIn": 3600,
  "userId": 2, "nickname": "테스트회원", "role": "USER" }
```

- 요청 헤더: `Authorization: Bearer {accessToken}`
- 유효 시간 **1시간**, **리프레시 토큰 없음** → 만료되면 다시 로그인
- 로그아웃 API 없음 → 프론트에서 토큰만 삭제
- 앱 시작(새로고침) 시 `GET /api/users/me` 로 토큰이 아직 유효한지, 닉네임·권한을 다시 확인하세요

### ⚠️ 만료된 토큰을 공개 API 에 보내면 "비회원"으로 처리됩니다

로그인이 필요 없는 API(글 목록·상세·작성, AI 검색, 랭킹, 칵테일 등)는 토큰이 **만료·잘못돼도 401 을 주지 않고 비회원으로 처리**합니다.

| 상황 | 결과 |
|---|---|
| 만료 토큰으로 글 상세 조회 | 200, 하지만 `mine: false`, `myVote: null` (내 글인데 수정 버튼이 사라짐) |
| 만료 토큰으로 글 작성 | 400 **P006** "비회원은 닉네임과 비밀번호를 입력해야 합니다" (401 이 아님!) |
| 만료 토큰으로 AI 검색 | 200, `liked` 가 전부 false |
| 만료 토큰으로 회원 전용 API (댓글 작성, 좋아요, 추천, 마이 페이지) | 401 **U006** |

→ **로그인 시각 + `expiresIn`** 으로 만료 시각을 저장해 두고, 만료됐으면 요청 전에 로그아웃 처리하는 것을 권장합니다.

### 권한·정지

- 로그인 응답의 `role` 로 관리자 메뉴를 보여 줄지 결정 (`USER` / `ADMIN`). 실제 권한 검사는 서버가 합니다.
- 관리자가 권한을 바꾸거나 정지하면 **다음 요청부터 바로 적용**됩니다 (토큰을 다시 받을 필요 없음)
  - 정지된 회원: 로그인 시 403 U004, 기존 토큰으로 회원 API 호출 시 403 U004
  - 저장해 둔 `role` 은 바뀌지 않으므로, 관리자 화면 진입 시 `/api/users/me` 로 다시 확인하면 안전합니다

### 회원가입 입력 규칙 (프론트에서도 같은 규칙으로 검사)

| 필드 | 규칙 |
|---|---|
| `loginId` | 영문·숫자 4~30자 |
| `password` | 8~50자 |
| `nickname` | 2~30자 |
| `email` | 선택, 이메일 형식 |

- 중복 확인: `GET /api/auth/check-login-id?loginId=`, `GET /api/auth/check-nickname?nickname=` → `data: true` 면 **사용 가능**

## 5. 목록·페이지

- 페이지 번호는 **0부터** ⚠️ (화면의 1페이지 = `page=0`)
- `size` 기본 20, 최대 50 (넘으면 50으로 자름)
- 페이지 응답 형식:

```jsonc
{ "content": [ ... ], "page": 0, "size": 20, "totalElements": 135, "totalPages": 7, "last": false }
```

- **페이지가 아닌 배열**로 주는 API: 댓글 목록, 랭킹, 재료 목록, 보유 재료로 찾기 → `data` 가 바로 배열

## 6. 날짜

- 형식: `"2026-12-02T11:36:35.809238"` - **시간대 표시 없는 한국 시간(KST)**, 소수점 자릿수는 값마다 다름 ⚠️
  - `new Date(값)` 은 브라우저 시간대 기준으로 해석 → 한국 사용자는 문제없음
  - dayjs 등을 쓰면 그대로 파싱하면 됩니다 (UTC 로 변환하지 마세요)
- 게시 글 `updatedAt` 은 **수정한 적 없으면 null** → "(수정됨)" 표시에 사용

## 7. 게시판

### 회원 글 vs 비회원 글

| | 회원 | 비회원 |
|---|---|---|
| 글 작성 | 토큰만 (`guestName`·`guestPassword` 보내도 무시) | `guestName`(2~30자), `guestPassword`(4~20자) **필수** |
| 글 수정·삭제 | 본인 글만 | 비밀번호 확인 |
| 댓글·추천·좋아요 | 가능 | **불가** (401) → 로그인 유도 |

- 비회원은 **회원이 쓰는 닉네임**을 쓸 수 없음 → 409 P007
- 관리자는 모든 글·댓글 삭제 가능

### 상세 응답에서 버튼 표시

| 필드 | 사용 |
|---|---|
| `mine: true` | 수정·삭제 버튼 표시 (로그인한 본인 글) |
| `guest: true` | 비회원 글 → 수정·삭제 시 비밀번호 입력창 |
| `myVote` | `"UP"` / `"DOWN"` / `null` → 이미 누른 버튼 표시 |
| `writerIp` | 비회원 글만 `"123.45"` 처럼 앞부분만 (회원 글은 null) |
| `best` | 개념글 표시 |

- 상세 조회 시마다 조회수가 오릅니다 → React StrictMode(개발 모드)에서는 useEffect 가 두 번 실행돼 **조회수가 2씩 오를 수 있음** (배포 빌드에서는 정상) ⚠️

### 비회원 글 수정·삭제 흐름

1. 수정 버튼 → 비밀번호 입력 → `POST /api/posts/{id}/verify-password` `{ "guestPassword": "1234" }` (틀리면 403 P002)
2. 수정 저장: `PUT /api/posts/{id}` body 에 **`guestPassword` 를 다시 포함** (1번 확인만으로 통과되지 않음) ⚠️
3. 삭제: **DELETE 인데 body 가 있음** ⚠️

```js
axios.delete(`/api/posts/${id}`, { data: { guestPassword } });   // axios 는 data 옵션으로
fetch(`/api/posts/${id}`, { method: 'DELETE', headers: { 'Content-Type': 'application/json' },
                            body: JSON.stringify({ guestPassword }) });
```

### 글 수정은 전체 교체

`PUT` 이므로 `title`, `content` 는 필수이고, 술·안주 태그(`drinkName`, `foodName`)도 **기존 값을 같이 보내야 유지**됩니다 (빼면 삭제됨). ⚠️

### 목록·검색

- `GET /api/posts?page=0&size=20` 전체 (최신순)
- `?best=true` 개념글만
- `?type=title|content|writer&keyword=검색어` 검색 (개념글 안에서 검색: `best=true` 함께)
- 잘못된 `type` → 400 P008

### 추천·비추천

- `POST /api/posts/{id}/votes` `{ "type": "UP" }` 또는 `"DOWN"`
- **1인 1회, 변경·취소 불가** → 누른 뒤에는 버튼 비활성화 (중복 409 P004)
- **본인 글은 불가** → `mine: true` 면 버튼 숨김 (400 P009)
- 응답의 `upCount`, `downCount` 로 화면 숫자 갱신, `becameBest: true` 면 "개념글이 되었습니다" 알림
- 추천 10개가 되면 개념글 자동 등록

### 댓글

- 목록: `GET /api/posts/{id}/comments` (오래된 순, 페이지 없음, 비회원도 조회)
- 작성: 회원만, 1000자 이하 → 응답으로 작성된 댓글 객체를 주므로 목록에 바로 추가 가능
- 삭제: `DELETE /api/comments/{commentId}` (경로가 `/api/posts/...` 아님 ⚠️), `mine: true` 일 때 삭제 버튼

### 술·안주 태그와 조합

회원이 글에 술·안주 태그를 **둘 다** 달면 그 조합이 AI 페어링 검색 결과에 `source: "USER"` 로 나타납니다. (비회원 글은 등록 안 됨)

## 8. AI 페어링 검색 ⚠️ (가장 주의)

```
GET /api/pairings/search?drink=소주     술 → 어울리는 안주
GET /api/pairings/search?food=삼겹살    안주 → 어울리는 술
```

- `drink` 와 `food` 중 **정확히 하나만** (둘 다 / 둘 다 없음 → 400 A005)
- 비회원도 사용 가능

### 응답

```jsonc
{
  "searchType": "DRINK",       // DRINK / FOOD
  "keyword": "소주",            // 서버가 정리한 검색어 (화면 제목에는 이 값 사용)
  "category": "소주",           // 검색한 술/안주의 분류 (null 가능)
  "fromCache": false,          // true = 저장된 결과로 즉시 응답
  "sample": false,             // true = 서버에 AI 키가 없어 샘플 데이터 (개발 환경)
  "pairings": [
    { "pairingId": 12, "drinkName": "소주", "drinkCategory": "소주",
      "foodName": "삼겹살", "foodCategory": "고기",
      "source": "AI",           // AI / USER
      "reason": "기름진 맛을 소주가 깔끔하게 잡아 줍니다.",   // USER 조합은 null 가능
      "likeCount": 3, "liked": false }
  ]
}
```

### 주의할 점

| 항목 | 내용 |
|---|---|
| **응답 시간** | 처음 검색하는 이름은 AI 호출로 **수 초~수십 초** → 로딩 표시 필수, 두 번째부터는 즉시 |
| **타임아웃** | axios 기본값(무제한)은 괜찮지만, 공통 timeout 을 짧게(예: 10초) 잡았다면 이 API 만 **60초 이상**으로 |
| **중복 클릭** | 검색 중에는 버튼 비활성화 (같은 검색이 AI 를 두 번 호출하면 호출 횟수만 낭비) |
| **호출 제한** | AI 호출은 회원별(비회원은 IP별) **1시간 30회** → 429 C008 "잠시 후 다시 시도" 안내 (저장된 결과 응답은 제한 없음) |
| **AI 오류** | 502 A001 → "잠시 후 다시 시도" + 재시도 버튼 |
| **결과 없음** | 술/안주가 아닌 검색어(예: "자동차")면 `pairings: []` → "술이나 안주 이름을 입력해 주세요" 안내 |
| **입력 규칙** | 한글·영문·숫자·공백·일부 기호(`()&'·.-`), **30자 이하** → 아니면 400 A004. 프론트에서도 미리 검사 권장 |
| **검색어 변환** | 앞뒤 공백 제거, 연속 공백 1칸, **영문은 소문자**로 저장 → `"Red Wine"` 검색 시 결과의 이름은 `"red wine"` |
| **동의어** | "삼겹살" 과 "삼겹살 구이" 는 다른 검색어로 취급 |
| **정렬** | 좋아요 많은 순 |

```js
const MAX = 30;
const VALID = /^[가-힣ㄱ-ㅎㅏ-ㅣa-zA-Z0-9 ()&'·.\-]+$/;
const ok = (q) => q.trim().length > 0 && q.trim().length <= MAX && VALID.test(q.trim());
```

## 9. 좋아요·랭킹·메인·마이 페이지

| 기능 | API | 비고 |
|---|---|---|
| 좋아요 / 취소 | `POST` / `DELETE /api/pairings/{id}/likes` | 회원만. 응답 `{ pairingId, liked, likeCount }` 로 화면 갱신 |
| 조합 상세 | `GET /api/pairings/{id}` | |
| 인기 랭킹 | `GET /api/pairings/ranking?period=all&size=10` | `period=week` 은 최근 7일 좋아요 기준. 좋아요 0개 조합은 안 나옴 |
| 메인 | `GET /api/main` | `topPairings`(전체 10), `weeklyPairings`(이번 주 10), `bestPosts`(5), `recentPosts`(5) |
| 내가 좋아요한 조합 | `GET /api/users/me/likes?page=0` | 페이지 응답, 각 항목 `{ likedAt, pairing }` |
| 내가 쓴 글 | `GET /api/users/me/posts?page=0` | 페이지 응답 |
| 내 정보 | `GET /api/users/me` | |

- 이미 좋아요한 조합에 다시 좋아요 → 409 A003 / 안 누른 조합 취소 → 404 A006
  → 빠른 연타로 생기므로 **요청 중 버튼 비활성화**, 409·404 는 화면 상태만 맞추고 에러 표시 생략해도 됨
- 랭킹 항목 형식: `{ rank, periodLikes, pairing: { ...조합 } }` → `periodLikes` 는 기간 내 좋아요 수 (주간이면 전체 `likeCount` 와 다를 수 있음)
- 공개 화면(검색·랭킹·메인)에서도 **로그인 상태면 토큰을 보내야** `liked` 가 채워집니다 ⚠️

## 10. 칵테일

| 기능 | API |
|---|---|
| 목록 (이름순, 이름 검색) | `GET /api/cocktails?keyword=mojito&page=0` |
| 상세 (레시피·재료·용량) | `GET /api/cocktails/{id}` |
| 재료 목록 (보유 재료 선택용) | `GET /api/ingredients?keyword=` → 배열 |
| 보유 재료로 만들 수 있는 칵테일 | `GET /api/cocktails/makeable?ingredientIds=1,2,3` → 배열 |
| AI 안주 추천 | `GET /api/cocktails/{id}/food-recommendations` |

- 칵테일 이름·레시피·재료는 **영문** (TheCocktailDB 원본 그대로)
- `abv`(도수)는 **null 인 경우가 많음** (원본에 없음) → "도수 정보 없음" 처리 ⚠️
- `imageUrl`, `glass`, 재료 `type`·`amount` 도 null 가능
- 이미지 주소는 `www.thecocktaildb.com` 이미지 → 그대로 `<img src>` 사용
- 보유 재료로 찾기는 **필요한 재료가 전부 있는** 칵테일만 (일부만 있으면 안 나옴)
  - 재료 번호 **최대 50개** (넘으면 400 K003), 하나도 안 고르면 빈 배열
  - 쿼리 형식: `ingredientIds=1,2,3` (쉼표) 또는 `ingredientIds=1&ingredientIds=2` 둘 다 가능
- AI 안주 추천도 처음엔 수 초 걸리고 호출 제한(1시간 30회)을 AI 페어링 검색과 **함께** 씁니다
  - 응답 `{ cocktailId, cocktailName, fromCache, sample, foods: [{ foodName, foodCategory, reason }] }`
  - 안주 이름은 한글

## 11. 관리자 화면

모두 `ADMIN` 토큰 필요 (일반 회원 403, 비로그인 401)

| 기능 | API |
|---|---|
| 회원 목록 | `GET /api/admin/users?keyword=&status=ACTIVE\|BANNED&page=0` |
| 권한 변경 | `PATCH /api/admin/users/{id}/role` `{ "role": "ADMIN" }` |
| 정지 / 해제 | `PATCH /api/admin/users/{id}/status` `{ "status": "BANNED" }` / `"ACTIVE"` |
| 개념글 등록 / 해제 | `PATCH /api/admin/posts/{id}/best` `{ "best": false }` |
| 글 / 댓글 / 조합 삭제 | `DELETE /api/admin/posts/{id}`, `/api/admin/comments/{id}`, `/api/admin/pairings/{id}` |
| 칵테일 등록 / 수정 / 삭제 | `POST /api/admin/cocktails`, `PUT` / `DELETE /api/admin/cocktails/{id}` |
| 재료 등록 / 수정 / 삭제 | `POST /api/admin/ingredients`, `PUT` / `DELETE /api/admin/ingredients/{id}` |
| TheCocktailDB 적재 | `POST /api/admin/cocktails/import?letters=abc` (비우면 전체, **1~2분** 걸림) |

- **본인 계정**의 권한·정지는 변경 불가 (400 M001) → 목록에서 본인 행은 버튼 숨김
- 해제한 개념글은 추천이 늘어도 자동으로 다시 등록되지 않음 (필요하면 다시 `best: true`)
- 칵테일 등록·수정 body (수정 시 **재료 목록은 통째로 교체**):

```json
{ "name": "Gin Tonic", "abv": 12.5, "glass": "Highball glass",
  "instructions": "Build over ice.", "imageUrl": null,
  "ingredients": [ { "ingredientId": 1, "amount": "45 ml" }, { "ingredientId": 2, "amount": "120 ml" } ] }
```

  - 재료는 1개 이상, 같은 재료 두 번 → 400 K007, 없는 재료 번호 → 404 K002
- 재료 이름은 대소문자 무시하고 중복 불가 (409 K005), 칵테일에서 쓰는 재료는 삭제 불가 (409 K006)
- 적재 응답의 `failedLetters` 가 있으면 그 글자만 다시 실행하면 됩니다

## 12. 상태 코드별 처리 요약

| HTTP | 언제 | 처리 |
|---|---|---|
| 400 | 입력값 오류 | `error.message` 표시 |
| 401 | 로그인 필요 / 토큰 만료 (C002, U006) / 로그인 실패 (U003) | 토큰 삭제 → 로그인 화면 (로그인 화면 자체의 U003 은 메시지만) |
| 403 | 권한 없음 (C003), 정지 회원 (U004), 비회원 비밀번호 틀림 (P002), 남의 글 (P003) | 메시지 표시, U004 는 로그아웃 |
| 404 | 없는 글·댓글·조합·칵테일 | "삭제되었거나 없는 페이지" |
| 409 | 중복 (아이디·닉네임·추천·좋아요·재료) | 메시지 표시 또는 화면 상태 동기화 |
| 429 | AI 호출 한도 초과 (C008) | "잠시 후 다시 시도" |
| 500 | 서버 오류 | 공통 에러 화면, 백엔드에 알려 주세요 |
| 502 | AI·TheCocktailDB 오류 (A001, K004) | 재시도 버튼 |

## 13. 연동 전 체크리스트

- [ ] 공통 axios 인스턴스: `baseURL`, 토큰 헤더 자동 추가, `res.data.data` 풀기, 401 처리
- [ ] 토큰 만료 시각 저장 → 만료 시 자동 로그아웃 (만료 토큰은 공개 API 에서 비회원 취급)
- [ ] 생성 API 는 201 → 성공 판단을 `2xx` 로
- [ ] 페이지 번호 0부터
- [ ] 비회원 글 삭제는 DELETE body (`axios.delete(url, { data })`)
- [ ] 글 수정 시 술·안주 태그도 함께 전송
- [ ] AI 검색·칵테일 추천: 로딩 표시, 긴 타임아웃, 버튼 중복 클릭 방지, 429·502·빈 결과 처리
- [ ] 로그인 상태면 공개 API 에도 토큰 전송 (`liked`, `mine`, `myVote`)
- [ ] 칵테일 `abv`·`imageUrl` null 처리
- [ ] 배포 시 프론트 도메인 → 백엔드 CORS 설정 요청
