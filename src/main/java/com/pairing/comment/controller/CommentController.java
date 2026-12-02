package com.pairing.comment.controller;

import com.pairing.comment.dto.CommentCreateRequest;
import com.pairing.comment.dto.CommentResponse;
import com.pairing.comment.service.CommentService;
import com.pairing.global.common.ApiResponse;
import com.pairing.global.security.LoginUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 댓글. 권한은 SecurityConfig 에서 처리
 *  - GET  /api/posts/{id}/comments : 전체
 *  - POST /api/posts/{id}/comments : 회원
 *  - DELETE /api/comments/{id}     : 회원 (본인·관리자 확인은 서비스)
 */
@Tag(name = "댓글")
@RestController
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    @Operation(summary = "댓글 목록 (오래된 순)")
    @GetMapping("/api/posts/{postId}/comments")
    public ApiResponse<List<CommentResponse>> list(@PathVariable Long postId,
                                                   @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.ok(commentService.getComments(postId, loginUser));
    }

    @Operation(summary = "댓글 작성 (회원)", description = "응답: 작성된 댓글")
    @PostMapping("/api/posts/{postId}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CommentResponse> create(@PathVariable Long postId,
                                               @Valid @RequestBody CommentCreateRequest request,
                                               @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.ok(commentService.create(postId, request, loginUser));
    }

    @Operation(summary = "댓글 삭제 (본인 또는 관리자)")
    @DeleteMapping("/api/comments/{commentId}")
    public ApiResponse<Void> delete(@PathVariable Long commentId,
                                    @AuthenticationPrincipal LoginUser loginUser) {
        commentService.delete(commentId, loginUser);
        return ApiResponse.ok();
    }
}
