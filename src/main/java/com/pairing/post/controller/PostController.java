package com.pairing.post.controller;

import com.pairing.global.common.ApiResponse;
import com.pairing.global.common.PageResponse;
import com.pairing.global.security.LoginUser;
import com.pairing.post.dto.GuestPasswordRequest;
import com.pairing.post.dto.PostCreateRequest;
import com.pairing.post.dto.PostDetailResponse;
import com.pairing.post.dto.PostListResponse;
import com.pairing.post.dto.PostUpdateRequest;
import com.pairing.post.dto.VoteRequest;
import com.pairing.post.dto.VoteResponse;
import com.pairing.post.service.PostService;
import com.pairing.post.service.PostVoteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * 조합 게시판 - 게시 글.
 * 모든 API 비회원 호출 가능 (SecurityConfig: /api/posts/** permitAll). 작성자 확인은 서비스에서 합니다.
 * loginUser 는 비회원이면 null.
 */
@Tag(name = "게시판")
@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
public class PostController {

    private final PostService postService;
    private final PostVoteService postVoteService;

    @Operation(summary = "게시 글 목록 / 개념글 / 검색",
            description = "keyword 가 없으면 전체 목록. best=true 면 개념글만. 최신순, size 최대 50")
    @GetMapping
    public ApiResponse<PageResponse<PostListResponse>> list(
            @Parameter(description = "개념글만 보기") @RequestParam(defaultValue = "false") boolean best,
            @Parameter(description = "검색 조건: title / content / writer") @RequestParam(defaultValue = "title") String type,
            @Parameter(description = "검색어") @RequestParam(required = false) String keyword,
            @Parameter(description = "페이지 (0부터)") @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(postService.getList(best, type, keyword, page, size));
    }

    @Operation(summary = "게시 글 상세 (조회수 +1)")
    @GetMapping("/{postId}")
    public ApiResponse<PostDetailResponse> detail(@PathVariable Long postId,
                                                  @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.ok(postService.getDetail(postId, loginUser));
    }

    @Operation(summary = "게시 글 작성", description = "비회원은 guestName, guestPassword 필수. 응답: 생성된 글 번호")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Long> create(@Valid @RequestBody PostCreateRequest request,
                                    @AuthenticationPrincipal LoginUser loginUser,
                                    HttpServletRequest httpRequest) {
        // 배포 시 리버스 프록시(Nginx 등) 뒤에 있으면 application-prod.yml 의
        // server.forward-headers-strategy 설정 덕분에 실제 사용자 IP 가 들어옵니다.
        return ApiResponse.ok(postService.create(request, loginUser, httpRequest.getRemoteAddr()));
    }

    @Operation(summary = "게시 글 수정", description = "비회원 글이면 guestPassword 필수")
    @PutMapping("/{postId}")
    public ApiResponse<Void> update(@PathVariable Long postId,
                                    @Valid @RequestBody PostUpdateRequest request,
                                    @AuthenticationPrincipal LoginUser loginUser) {
        postService.update(postId, request, loginUser);
        return ApiResponse.ok();
    }

    @Operation(summary = "게시 글 삭제",
            description = "비회원 글이면 body 에 {\"guestPassword\":\"...\"}. 관리자는 모든 글 삭제 가능. "
                    + "axios: axios.delete(url, { data: { guestPassword } })")
    @DeleteMapping("/{postId}")
    public ApiResponse<Void> delete(@PathVariable Long postId,
                                    @RequestBody(required = false) GuestPasswordRequest request,
                                    @AuthenticationPrincipal LoginUser loginUser) {
        postService.delete(postId, loginUser, request == null ? null : request.guestPassword());
        return ApiResponse.ok();
    }

    @Operation(summary = "비회원 글 비밀번호 확인", description = "수정 화면 진입 전 확인용. 틀리면 403(P002)")
    @PostMapping("/{postId}/verify-password")
    public ApiResponse<Void> verifyPassword(@PathVariable Long postId,
                                            @RequestBody GuestPasswordRequest request) {
        postService.verifyGuestPassword(postId, request.guestPassword());
        return ApiResponse.ok();
    }

    @Operation(summary = "추천 / 비추천 (회원)",
            description = "body: {\"type\":\"UP\"} 또는 {\"type\":\"DOWN\"}. 1인 1회, 본인 글 불가. "
                    + "추천 " + com.pairing.post.domain.Post.BEST_THRESHOLD + "개 이상이면 개념글 자동 등록")
    @PostMapping("/{postId}/votes")
    public ApiResponse<VoteResponse> vote(@PathVariable Long postId,
                                          @Valid @RequestBody VoteRequest request,
                                          @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.ok(postVoteService.vote(postId, request.type(), loginUser));
    }
}
