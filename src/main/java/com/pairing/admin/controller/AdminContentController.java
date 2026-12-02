package com.pairing.admin.controller;

import com.pairing.admin.dto.BestChangeRequest;
import com.pairing.admin.service.AdminContentService;
import com.pairing.comment.service.CommentService;
import com.pairing.global.common.ApiResponse;
import com.pairing.global.security.LoginUser;
import com.pairing.post.service.PostService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "관리자 - 게시판·조합")
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminContentController {

    private final AdminContentService adminContentService;
    private final PostService postService;
    private final CommentService commentService;

    @Operation(summary = "개념글 등록 / 해제",
            description = "해제한 글은 이후 추천이 늘어도 다시 자동 등록되지 않음 (필요하면 여기서 다시 등록)")
    @PatchMapping("/posts/{postId}/best")
    public ApiResponse<Map<String, Boolean>> changeBest(@PathVariable Long postId,
                                                        @Valid @RequestBody BestChangeRequest req) {
        return ApiResponse.ok(Map.of("best", adminContentService.changeBest(postId, req.best())));
    }

    @Operation(summary = "게시 글 삭제 (댓글·추천 기록 함께 삭제)")
    @DeleteMapping("/posts/{postId}")
    public ApiResponse<Void> deletePost(@PathVariable Long postId, @AuthenticationPrincipal LoginUser admin) {
        postService.delete(postId, admin, null);
        return ApiResponse.ok();
    }

    @Operation(summary = "댓글 삭제")
    @DeleteMapping("/comments/{commentId}")
    public ApiResponse<Void> deleteComment(@PathVariable Long commentId, @AuthenticationPrincipal LoginUser admin) {
        commentService.delete(commentId, admin);
        return ApiResponse.ok();
    }

    @Operation(summary = "조합 삭제 (잘못된 AI 추천·스팸 조합, 좋아요 기록 함께 삭제)")
    @DeleteMapping("/pairings/{pairingId}")
    public ApiResponse<Void> deletePairing(@PathVariable Long pairingId) {
        adminContentService.deletePairing(pairingId);
        return ApiResponse.ok();
    }
}
