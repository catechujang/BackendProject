package com.pairing.post;

import com.pairing.comment.domain.Comment;
import com.pairing.comment.repository.CommentRepository;
import com.pairing.post.domain.Post;
import com.pairing.post.repository.PostRepository;
import com.pairing.support.ApiTestSupport;
import com.pairing.user.domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class PostApiTest extends ApiTestSupport {

    @Autowired PostRepository postRepository;
    @Autowired CommentRepository commentRepository;

    User member;
    User other;

    @BeforeEach
    void setUp() {
        member = createUser("member1", "회원1");
        other = createUser("member2", "회원2");
    }

    private Long createGuestPost(String password) {
        return postRepository.save(Post.ofGuest("손님", passwordEncoder.encode(password),
                "비회원 글", "내용", "소주", "삼겹살", "123.45.67.89")).getId();
    }

    private Long createMemberPost(User writer, String title) {
        return postRepository.save(Post.ofMember(writer, title, "내용", "맥주", "치킨", "1.1.1.1")).getId();
    }

    @Nested
    @DisplayName("작성")
    class Create {

        @Test
        void 회원은_토큰만으로_작성하고_비회원정보는_무시된다() throws Exception {
            String body = mockMvc.perform(post("/api/posts")
                            .header("Authorization", bearer(member))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(Map.of("title", " 소주엔 삼겹살 ", "content", "최고",
                                    "drinkName", "소주", "foodName", " ", "guestName", "무시됨"))))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.success").value(true))
                    .andReturn().getResponse().getContentAsString();

            Long id = objectMapper.readTree(body).path("data").asLong();
            Post saved = postRepository.findWithUserById(id).orElseThrow();
            assertThat(saved.isGuestPost()).isFalse();
            assertThat(saved.getGuestName()).isNull();
            assertThat(saved.getTitle()).isEqualTo("소주엔 삼겹살");
            assertThat(saved.getFoodName()).isNull();            // 공백 태그는 null 로 저장
            assertThat(saved.getUpdatedAt()).isNull();
        }

        @Test
        void 비회원은_닉네임과_비밀번호로_작성하고_비밀번호는_암호화된다() throws Exception {
            String body = mockMvc.perform(post("/api/posts")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(Map.of("title", "제목", "content", "내용",
                                    "guestName", "지나가던손님", "guestPassword", "1234"))))
                    .andExpect(status().isCreated())
                    .andReturn().getResponse().getContentAsString();

            Post saved = postRepository.findById(objectMapper.readTree(body).path("data").asLong()).orElseThrow();
            assertThat(saved.isGuestPost()).isTrue();
            assertThat(saved.getGuestPassword()).isNotEqualTo("1234");
            assertThat(passwordEncoder.matches("1234", saved.getGuestPassword())).isTrue();
            assertThat(saved.getWriterIp()).isNotBlank();
        }

        @Test
        void 비회원이_닉네임이나_비밀번호를_빠뜨리면_400() throws Exception {
            mockMvc.perform(post("/api/posts")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(Map.of("title", "제목", "content", "내용", "guestName", "손님"))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("P006"));
        }

        @Test
        void 비회원이_회원_닉네임을_쓰면_409() throws Exception {
            mockMvc.perform(post("/api/posts")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(Map.of("title", "제목", "content", "내용",
                                    "guestName", "회원1", "guestPassword", "1234"))))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.error.code").value("P007"));
        }

        @Test
        void 제목이_비어있으면_400() throws Exception {
            mockMvc.perform(post("/api/posts")
                            .header("Authorization", bearer(member))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(Map.of("title", "", "content", "내용"))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("C001"))
                    .andExpect(jsonPath("$.error.message", containsString("title")));
        }
    }

    @Nested
    @DisplayName("조회")
    class Read {

        @Test
        void 상세를_보면_조회수가_오르고_비회원글은_IP가_마스킹된다() throws Exception {
            Long id = createGuestPost("1234");

            mockMvc.perform(get("/api/posts/{id}", id))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.viewCount").value(1))
                    .andExpect(jsonPath("$.data.writerName").value("손님"))
                    .andExpect(jsonPath("$.data.guest").value(true))
                    .andExpect(jsonPath("$.data.mine").value(false))
                    .andExpect(jsonPath("$.data.writerIp").value("123.45"));

            mockMvc.perform(get("/api/posts/{id}", id))
                    .andExpect(jsonPath("$.data.viewCount").value(2));
        }

        @Test
        void 회원글_상세는_본인이면_mine_true_이고_IP는_숨긴다() throws Exception {
            Long id = createMemberPost(member, "회원 글");

            mockMvc.perform(get("/api/posts/{id}", id).header("Authorization", bearer(member)))
                    .andExpect(jsonPath("$.data.mine").value(true))
                    .andExpect(jsonPath("$.data.writerName").value("회원1"))
                    .andExpect(jsonPath("$.data.writerIp").value(nullValue()));

            mockMvc.perform(get("/api/posts/{id}", id).header("Authorization", bearer(other)))
                    .andExpect(jsonPath("$.data.mine").value(false));
        }

        @Test
        void 없는_글은_404() throws Exception {
            mockMvc.perform(get("/api/posts/{id}", 99999))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error.code").value("P001"));
        }

        @Test
        void 목록은_최신순이고_댓글수와_페이지정보를_준다() throws Exception {
            Long first = createMemberPost(member, "첫 글");
            Long second = createGuestPost("1234");
            Post firstPost = postRepository.findById(first).orElseThrow();
            commentRepository.save(new Comment(firstPost, other, "댓글1"));
            commentRepository.save(new Comment(firstPost, other, "댓글2"));

            mockMvc.perform(get("/api/posts").param("size", "10"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.content", hasSize(2)))
                    .andExpect(jsonPath("$.data.content[0].postId").value(second))
                    .andExpect(jsonPath("$.data.content[0].commentCount").value(0))
                    .andExpect(jsonPath("$.data.content[1].postId").value(first))
                    .andExpect(jsonPath("$.data.content[1].commentCount").value(2))
                    .andExpect(jsonPath("$.data.totalElements").value(2))
                    .andExpect(jsonPath("$.data.page").value(0))
                    .andExpect(jsonPath("$.data.last").value(true));
        }

        @Test
        void 페이지_크기는_최대_50으로_제한된다() throws Exception {
            mockMvc.perform(get("/api/posts").param("size", "1000"))
                    .andExpect(jsonPath("$.data.size").value(50));
        }

        @Test
        void 제목_내용_작성자로_검색한다() throws Exception {
            createMemberPost(member, "와인과 치즈");
            createGuestPost("1234");   // 제목: 비회원 글, 작성자: 손님

            mockMvc.perform(get("/api/posts").param("type", "title").param("keyword", "치즈"))
                    .andExpect(jsonPath("$.data.content", hasSize(1)))
                    .andExpect(jsonPath("$.data.content[0].title").value("와인과 치즈"));

            mockMvc.perform(get("/api/posts").param("type", "writer").param("keyword", "손님"))
                    .andExpect(jsonPath("$.data.content", hasSize(1)))
                    .andExpect(jsonPath("$.data.content[0].guest").value(true));

            mockMvc.perform(get("/api/posts").param("type", "writer").param("keyword", "회원1"))
                    .andExpect(jsonPath("$.data.content", hasSize(1)));

            mockMvc.perform(get("/api/posts").param("type", "content").param("keyword", "없는말"))
                    .andExpect(jsonPath("$.data.content", hasSize(0)));
        }

        @Test
        void 잘못된_검색조건은_400() throws Exception {
            mockMvc.perform(get("/api/posts").param("type", "drink").param("keyword", "소주"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("P008"));
        }

        @Test
        void 개념글만_조회하고_개념글_안에서_검색한다() throws Exception {
            Long bestId = createMemberPost(member, "개념 조합");
            createMemberPost(member, "일반 조합");
            for (int i = 0; i < Post.BEST_THRESHOLD; i++) postRepository.increaseUpCount(bestId);
            postRepository.markBestIfReached(bestId, Post.BEST_THRESHOLD);

            mockMvc.perform(get("/api/posts").param("best", "true"))
                    .andExpect(jsonPath("$.data.content", hasSize(1)))
                    .andExpect(jsonPath("$.data.content[0].best").value(true));

            mockMvc.perform(get("/api/posts").param("best", "true").param("keyword", "조합"))
                    .andExpect(jsonPath("$.data.content", hasSize(1)));
        }

        @Test
        void 마이페이지_내가_쓴_글() throws Exception {
            createMemberPost(member, "내 글1");
            createMemberPost(member, "내 글2");
            createMemberPost(other, "남의 글");

            mockMvc.perform(get("/api/users/me/posts").header("Authorization", bearer(member)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.content", hasSize(2)))
                    .andExpect(jsonPath("$.data.content[*].writerName", everyItem(is("회원1"))));

            mockMvc.perform(get("/api/users/me/posts"))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Nested
    @DisplayName("수정")
    class Update {

        @Test
        void 회원은_본인_글만_수정할_수_있다() throws Exception {
            Long id = createMemberPost(member, "원래 제목");
            String body = json(Map.of("title", "바뀐 제목", "content", "바뀐 내용"));

            mockMvc.perform(put("/api/posts/{id}", id).header("Authorization", bearer(other))
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.error.code").value("P003"));

            mockMvc.perform(put("/api/posts/{id}", id)
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isForbidden());

            mockMvc.perform(put("/api/posts/{id}", id).header("Authorization", bearer(member))
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isOk());

            postRepository.flush();
            Post updated = postRepository.findById(id).orElseThrow();
            assertThat(updated.getTitle()).isEqualTo("바뀐 제목");
            assertThat(updated.getUpdatedAt()).isNotNull();
        }

        @Test
        void 비회원_글은_비밀번호가_맞아야_수정된다() throws Exception {
            Long id = createGuestPost("1234");

            mockMvc.perform(put("/api/posts/{id}", id).contentType(MediaType.APPLICATION_JSON)
                            .content(json(Map.of("title", "수정", "content", "수정", "guestPassword", "틀림"))))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.error.code").value("P002"));

            mockMvc.perform(put("/api/posts/{id}", id).contentType(MediaType.APPLICATION_JSON)
                            .content(json(Map.of("title", "수정", "content", "수정"))))
                    .andExpect(jsonPath("$.error.code").value("P002"));

            mockMvc.perform(put("/api/posts/{id}", id).contentType(MediaType.APPLICATION_JSON)
                            .content(json(Map.of("title", "수정", "content", "수정", "guestPassword", "1234"))))
                    .andExpect(status().isOk());
        }

        @Test
        void 비회원_비밀번호_확인() throws Exception {
            Long id = createGuestPost("1234");

            mockMvc.perform(post("/api/posts/{id}/verify-password", id).contentType(MediaType.APPLICATION_JSON)
                            .content(json(Map.of("guestPassword", "1234"))))
                    .andExpect(status().isOk());

            mockMvc.perform(post("/api/posts/{id}/verify-password", id).contentType(MediaType.APPLICATION_JSON)
                            .content(json(Map.of("guestPassword", "0000"))))
                    .andExpect(status().isForbidden());
        }
    }

    @Nested
    @DisplayName("삭제")
    class Delete {

        @Test
        void 비회원_글은_비밀번호로_삭제하고_댓글도_함께_지워진다() throws Exception {
            Long id = createGuestPost("1234");
            commentRepository.save(new Comment(postRepository.findById(id).orElseThrow(), member, "댓글"));

            mockMvc.perform(delete("/api/posts/{id}", id))
                    .andExpect(status().isForbidden());

            mockMvc.perform(delete("/api/posts/{id}", id).contentType(MediaType.APPLICATION_JSON)
                            .content(json(Map.of("guestPassword", "1234"))))
                    .andExpect(status().isOk());

            assertThat(postRepository.findById(id)).isEmpty();
            assertThat(commentRepository.findByPostIdOrderByIdAsc(id)).isEmpty();
        }

        @Test
        void 남의_회원_글은_삭제할_수_없다() throws Exception {
            Long id = createMemberPost(member, "글");

            mockMvc.perform(delete("/api/posts/{id}", id).header("Authorization", bearer(other)))
                    .andExpect(status().isForbidden());
            assertThat(postRepository.findById(id)).isPresent();
        }

        @Test
        void 관리자는_모든_글을_삭제할_수_있다() throws Exception {
            User admin = createAdmin("admin1");
            Long memberPost = createMemberPost(member, "글");
            Long guestPost = createGuestPost("1234");

            mockMvc.perform(delete("/api/posts/{id}", memberPost).header("Authorization", bearer(admin)))
                    .andExpect(status().isOk());
            mockMvc.perform(delete("/api/posts/{id}", guestPost).header("Authorization", bearer(admin)))
                    .andExpect(status().isOk());

            assertThat(postRepository.findAllById(java.util.List.of(memberPost, guestPost))).isEmpty();
        }
    }
}
