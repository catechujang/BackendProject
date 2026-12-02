#!/usr/bin/env python3
"""
실행 중인 서버에 실제 HTTP 요청을 보내 주요 기능을 한 번에 확인하는 E2E 점검 스크립트 (Python 3.8+, 추가 설치 없음)

  1) 서버 실행:  ./gradlew bootRun        (local 프로필 - admin / admin1234 자동 생성)
  2) 점검 실행:  python3 scripts/e2e_test.py
                 python3 scripts/e2e_test.py http://서버주소:8080

- 실행할 때마다 다른 이름(아이디·글 제목·재료)을 쓰므로 데이터가 있는 DB 에서도 여러 번 실행 가능
- 관리자 계정: admin / admin1234 로 로그인. prod 처럼 관리자가 없으면 E2E_ADMIN_LOGIN_ID / E2E_ADMIN_PASSWORD 환경 변수로 지정
- AI 키가 없으면 샘플 응답으로, 키가 있으면 실제 Claude 를 호출해서 확인 (실제 호출은 몇 초씩 걸림)
"""
import json
import os
import random
import string
import sys
import urllib.error
import urllib.parse
import urllib.request

BASE = (sys.argv[1] if len(sys.argv) > 1 else "http://localhost:8080").rstrip("/")
RID = "".join(random.choices(string.ascii_lowercase + string.digits, k=6))   # 이번 실행 구분용
passed, failed = 0, 0


def call(method, path, body=None, token=None):
    url = BASE + urllib.parse.quote(path, safe="/?=&,%")
    req = urllib.request.Request(url, method=method, data=json.dumps(body).encode() if body is not None else None)
    req.add_header("Content-Type", "application/json")
    if token:
        req.add_header("Authorization", "Bearer " + token)
    try:
        with urllib.request.urlopen(req, timeout=120) as r:
            raw = r.read()
            return r.status, (json.loads(raw) if raw else {})
    except urllib.error.HTTPError as e:
        raw = e.read()
        try:
            return e.code, json.loads(raw) if raw else {}
        except ValueError:
            return e.code, {}


def check(name, cond, info=None):
    global passed, failed
    if cond:
        passed += 1
        print("  OK   " + name)
    else:
        failed += 1
        print("  FAIL " + name + "\n       " + json.dumps(info, ensure_ascii=False)[:500])


def login(login_id, password):
    s, r = call("POST", "/api/auth/login", {"loginId": login_id, "password": password})
    return r["data"]["accessToken"] if s == 200 else None


def signup(login_id, nickname):
    call("POST", "/api/auth/signup", {"loginId": login_id, "password": "pass1234!", "nickname": nickname})
    return login(login_id, "pass1234!")


def section(title):
    print("\n[" + title + "]")


try:
    call("GET", "/api/main")
except urllib.error.URLError:
    sys.exit(f"서버에 연결할 수 없습니다: {BASE}  (먼저 ./gradlew bootRun)")

admin = login(os.environ.get("E2E_ADMIN_LOGIN_ID", "admin"), os.environ.get("E2E_ADMIN_PASSWORD", "admin1234"))
if not admin:
    sys.exit("관리자 로그인 실패 - E2E_ADMIN_LOGIN_ID / E2E_ADMIN_PASSWORD 환경 변수를 지정하세요")

u1 = signup("e2ea" + RID, "점검A" + RID)
u2 = signup("e2eb" + RID, "점검B" + RID)
voters = [signup(f"e2ev{i}{RID}", f"점검투표{i}{RID}") for i in range(11)]
print(f"실행 ID: {RID}  /  서버: {BASE}")

section("게시판")
s, r = call("POST", "/api/posts", {"title": f"[{RID}] 소주엔 삼겹살", "content": "국룰", "drinkName": "소주", "foodName": "삼겹살"}, u1)
check("회원 글 작성 (201)", s == 201, r)
post_id = r.get("data")
s, r = call("POST", "/api/posts", {"title": f"[{RID}] 비회원 글", "content": "내용", "guestName": "손님" + RID, "guestPassword": "1234"})
check("비회원 글 작성 (201)", s == 201, r)
guest_post_id = r.get("data")
s, r = call("GET", f"/api/posts/{post_id}")
check("상세 조회 → 조회수 1", s == 200 and r["data"]["viewCount"] == 1, r)
s, r = call("GET", f"/api/posts?type=title&keyword={RID}")
check("제목 검색", s == 200 and r["data"]["totalElements"] == 2, r)
s, r = call("POST", f"/api/posts/{post_id}/comments", {"content": "인정"}, u2)
check("댓글 작성", s in (200, 201), r)
s, r = call("GET", f"/api/posts/{post_id}/comments")
check("댓글 목록 (비회원도 조회)", s == 200 and len(r["data"]) == 1, r)
s, r = call("POST", f"/api/posts/{post_id}/votes", {"type": "UP"}, u1)
check("본인 글 추천 불가 (P009)", s == 400 and r["error"]["code"] == "P009", r)
for token in voters[:10]:
    s, r = call("POST", f"/api/posts/{post_id}/votes", {"type": "UP"}, token)
check("추천 10개 → 개념글 자동 등록", s == 200 and r["data"]["best"] and r["data"]["becameBest"], r)
s, r = call("POST", f"/api/posts/{post_id}/votes", {"type": "UP"}, voters[0])
check("중복 추천 409 (P004)", s == 409, r)
s, r = call("PATCH", f"/api/admin/posts/{post_id}/best", {"best": False}, admin)
check("관리자 개념글 해제", s == 200 and r["data"]["best"] is False, r)
s, r = call("POST", f"/api/posts/{post_id}/votes", {"type": "UP"}, voters[10])
check("해제 후 추천이 늘어도 다시 자동 등록 안 됨", s == 200 and r["data"]["upCount"] == 11 and not r["data"]["best"], r)
s, r = call("DELETE", f"/api/posts/{guest_post_id}", {"guestPassword": "0000"})
check("비회원 글 틀린 비밀번호로 삭제 → 403", s == 403, r)
s, r = call("DELETE", f"/api/posts/{guest_post_id}", {"guestPassword": "1234"})
check("비회원 글 비밀번호로 삭제", s == 200, r)

section("AI 페어링 (AI 키가 없으면 샘플 응답)")
s, r = call("GET", "/api/pairings/search?drink=소주")
check("술로 안주 검색", s == 200 and len(r["data"]["pairings"]) >= 1, r)
check("회원 글 태그(소주·삼겹살)가 USER 조합으로 등록됨",
      any(p["foodName"] == "삼겹살" for p in r["data"].get("pairings", [])), r)
food_name = "e2e 안주 " + RID
s, r = call("GET", f"/api/pairings/search?food={food_name}")
check("안주로 술 검색", s == 200, r)
s, r = call("GET", "/api/pairings/search?drink=소주")
pairing_id = r["data"]["pairings"][0]["pairingId"]
s, r = call("GET", "/api/pairings/search?drink=<script>")
check("허용되지 않는 검색어 400 (A004)", s == 400 and r["error"]["code"] == "A004", r)
s, r = call("GET", "/api/pairings/search")
check("검색어 없음 400 (A005)", s == 400 and r["error"]["code"] == "A005", r)

section("좋아요 · 랭킹 · 메인 · 마이 페이지")
s, r = call("POST", f"/api/pairings/{pairing_id}/likes", None, u1)
check("좋아요", s == 200 and r["data"]["liked"], r)
s, r = call("POST", f"/api/pairings/{pairing_id}/likes", None, u1)
check("중복 좋아요 409 (A003)", s == 409, r)
s, r = call("POST", f"/api/pairings/{pairing_id}/likes")
check("비회원 좋아요 401", s == 401, r)
s, r = call("GET", "/api/pairings/ranking?size=50", None, u1)
check("전체 랭킹에 포함 + liked 표시",
      s == 200 and any(x["pairing"]["pairingId"] == pairing_id and x["pairing"]["liked"] for x in r["data"]), r)
s, r = call("GET", "/api/pairings/ranking?period=week&size=50")
check("주간 랭킹에 포함", s == 200 and any(x["pairing"]["pairingId"] == pairing_id for x in r["data"]), r)
s, r = call("GET", f"/api/pairings/{pairing_id}", None, u1)
check("조합 상세", s == 200 and r["data"]["liked"], r)
s, r = call("GET", "/api/users/me/likes", None, u1)
check("마이 페이지 - 좋아요한 조합", s == 200 and r["data"]["totalElements"] == 1, r)
s, r = call("GET", "/api/users/me/posts", None, u1)
check("마이 페이지 - 내가 쓴 글", s == 200 and r["data"]["totalElements"] == 1, r)
s, r = call("GET", "/api/main")
check("메인 (비회원)", s == 200 and r["data"]["topPairings"] and r["data"]["recentPosts"], r)
s, r = call("DELETE", f"/api/pairings/{pairing_id}/likes", None, u1)
check("좋아요 취소", s == 200 and not r["data"]["liked"], r)

section("칵테일 · 관리자 칵테일 관리")
s, r = call("POST", "/api/admin/ingredients", {"name": f"E2E Gin {RID}", "type": "베이스 술"}, admin)
check("재료 등록 (201)", s == 201, r)
gin = r["data"]["ingredientId"]
s, r = call("POST", "/api/admin/ingredients", {"name": f"E2E Tonic {RID}"}, admin)
tonic = r["data"]["ingredientId"]
s, r = call("POST", "/api/admin/ingredients", {"name": f"e2e gin {RID}"}, admin)
check("재료 이름 중복 409 (대소문자 무시, K005)", s == 409, r)
s, r = call("POST", "/api/admin/cocktails", {
    "name": f"E2E Gin Tonic {RID}", "abv": 12, "glass": "Highball glass", "instructions": "Build over ice.",
    "ingredients": [{"ingredientId": gin, "amount": "45 ml"}, {"ingredientId": tonic, "amount": "120 ml"}]}, admin)
check("칵테일 등록 (201)", s == 201 and len(r["data"]["ingredients"]) == 2, r)
cocktail_id = r["data"]["cocktailId"]
s, r = call("PUT", f"/api/admin/cocktails/{cocktail_id}", {
    "name": f"E2E Gin Tonic {RID}", "abv": 10, "instructions": "Build over ice and stir.",
    "ingredients": [{"ingredientId": tonic, "amount": "100 ml"}, {"ingredientId": gin, "amount": "50 ml"}]}, admin)
check("칵테일 수정 (재료 교체)", s == 200 and r["data"]["ingredients"][1]["amount"] == "50 ml", r)
s, r = call("GET", f"/api/cocktails?keyword={RID.upper()}")
check("칵테일 이름 검색 (대소문자 무시)", s == 200 and r["data"]["totalElements"] == 1, r)
s, r = call("GET", f"/api/cocktails/{cocktail_id}")
check("칵테일 상세", s == 200 and len(r["data"]["ingredients"]) == 2, r)
s, r = call("GET", f"/api/cocktails/makeable?ingredientIds={gin},{tonic}")
check("보유 재료로 만들 수 있는 칵테일", s == 200 and [c["cocktailId"] for c in r["data"]] == [cocktail_id], r)
s, r = call("GET", f"/api/cocktails/makeable?ingredientIds={gin}")
check("재료가 부족하면 목록에 없음", s == 200 and cocktail_id not in [c["cocktailId"] for c in r["data"]], r)
s, r = call("GET", f"/api/ingredients?keyword={RID}")
check("재료 목록 검색", s == 200 and len(r["data"]) == 2, r)
s, r = call("GET", f"/api/cocktails/{cocktail_id}/food-recommendations")
check("칵테일 AI 안주 추천", s == 200 and r["data"]["foods"], r)
s, r = call("DELETE", f"/api/admin/ingredients/{gin}", None, admin)
check("사용 중인 재료 삭제 409 (K006)", s == 409, r)
s, r = call("DELETE", f"/api/admin/cocktails/{cocktail_id}", None, admin)
check("칵테일 삭제", s == 200, r)
s, r = call("DELETE", f"/api/admin/ingredients/{gin}", None, admin)
check("칵테일 삭제 후 재료 삭제", s == 200, r)
call("DELETE", f"/api/admin/ingredients/{tonic}", None, admin)

section("관리자 회원 관리")
s, r = call("GET", f"/api/admin/users?keyword=e2ea{RID}", None, admin)
check("회원 검색", s == 200 and r["data"]["totalElements"] == 1, r)
s, r = call("GET", f"/api/admin/users?keyword=e2eb{RID}", None, admin)
target = r["data"]["content"][0]["userId"]
s, r = call("PATCH", f"/api/admin/users/{target}/status", {"status": "BANNED"}, admin)
check("회원 정지", s == 200 and r["data"]["status"] == "BANNED", r)
s, r = call("GET", "/api/users/me", None, u2)
check("정지 회원은 기존 토큰도 403 (U004)", s == 403 and r["error"]["code"] == "U004", r)
s, r = call("PATCH", f"/api/admin/users/{target}/status", {"status": "ACTIVE"}, admin)
s, r = call("GET", "/api/users/me", None, u2)
check("정지 해제 후 다시 사용", s == 200, r)
s, r = call("GET", "/api/admin/users", None, u1)
check("일반 회원은 관리자 API 403", s == 403, r)

print(f"\n결과: {passed} OK, {failed} FAIL")
sys.exit(1 if failed else 0)
