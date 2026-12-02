package com.pairing.comment;

import com.pairing.comment.domain.Comment;
import com.pairing.comment.repository.CommentRepository;
import com.pairing.post.domain.Post;
import com.pairing.post.repository.PostRepository;
import com.pairing.support.ApiTestSupport;
import com.pairing.user.domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class CommentApiTest extends ApiTestSupport {

    @Autowired PostRepository postRepository;
    @Autowired CommentRepository commentRepository;

    User member;
    User other;
    Post post;

    @BeforeEach
    void setUp() {
        member = createUser("member1", "회원1");
        other = createUser("member2", "회원2");
        post = postRepository.save(Post.ofGuest("손님", "x", "제목", "내용", null, null, "1.1.1.1"));
    }

    @Test
    void 회원은_댓글을_작성할_수_있다() throws Exception {
        mockMvc.perform(post("/api/posts/{id}/comments", post.getId())
                        .header("Authorization", bearer(member))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("content", "  맛있겠다  "))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.writerName").value("회원1"))
                .andExpect(jsonPath("$.data.content").value("맛있겠다"))
                .andExpect(jsonPath("$.data.mine").value(true))
                .andExpect(jsonPath("$.data.postId").value(post.getId()));

        assertThat(commentRepository.findByPostIdOrderByIdAsc(post.getId())).hasSize(1);
    }

    @Test
    void 비회원은_댓글을_작성할_수_없다() throws Exception {
        mockMvc.perform(post("/api/posts/{id}/comments", post.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("content", "댓글"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("C002"));
    }

    @Test
    void 빈_댓글이나_없는_글에는_작성할_수_없다() throws Exception {
        mockMvc.perform(post("/api/posts/{id}/comments", post.getId())
                        .header("Authorization", bearer(member))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("content", " "))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/posts/{id}/comments", 99999)
                        .header("Authorization", bearer(member))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("content", "댓글"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("P001"));
    }

    @Test
    void 댓글_목록은_비회원도_볼_수_있고_오래된_순이다() throws Exception {
        commentRepository.save(new Comment(post, member, "첫 댓글"));
        commentRepository.save(new Comment(post, other, "두번째 댓글"));

        mockMvc.perform(get("/api/posts/{id}/comments", post.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(2)))
                .andExpect(jsonPath("$.data[0].content").value("첫 댓글"))
                .andExpect(jsonPath("$.data[0].mine").value(false))
                .andExpect(jsonPath("$.data[1].writerName").value("회원2"));

        mockMvc.perform(get("/api/posts/{id}/comments", post.getId()).header("Authorization", bearer(member)))
                .andExpect(jsonPath("$.data[0].mine").value(true))
                .andExpect(jsonPath("$.data[1].mine").value(false));
    }

    @Test
    void 없는_글의_댓글_목록은_404() throws Exception {
        mockMvc.perform(get("/api/posts/{id}/comments", 99999))
                .andExpect(status().isNotFound());
    }

    @Test
    void 댓글은_본인만_삭제할_수_있다() throws Exception {
        Long commentId = commentRepository.save(new Comment(post, member, "댓글")).getId();

        mockMvc.perform(delete("/api/comments/{id}", commentId).header("Authorization", bearer(other)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("P010"));

        mockMvc.perform(delete("/api/comments/{id}", commentId))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(delete("/api/comments/{id}", commentId).header("Authorization", bearer(member)))
                .andExpect(status().isOk());
        assertThat(commentRepository.findById(commentId)).isEmpty();
    }

    @Test
    void 관리자는_모든_댓글을_삭제할_수_있다() throws Exception {
        User admin = createAdmin("admin1");
        Long commentId = commentRepository.save(new Comment(post, member, "댓글")).getId();

        mockMvc.perform(delete("/api/comments/{id}", commentId).header("Authorization", bearer(admin)))
                .andExpect(status().isOk());
        assertThat(commentRepository.findById(commentId)).isEmpty();
    }

    @Test
    void 없는_댓글_삭제는_404() throws Exception {
        mockMvc.perform(delete("/api/comments/{id}", 99999).header("Authorization", bearer(member)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("P005"));
    }
}
