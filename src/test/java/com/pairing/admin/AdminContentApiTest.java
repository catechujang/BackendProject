package com.pairing.admin;

import com.pairing.comment.domain.Comment;
import com.pairing.comment.repository.CommentRepository;
import com.pairing.drink.domain.Drink;
import com.pairing.drink.repository.DrinkRepository;
import com.pairing.food.domain.Food;
import com.pairing.food.repository.FoodRepository;
import com.pairing.pairing.domain.Pairing;
import com.pairing.pairing.domain.PairingLike;
import com.pairing.pairing.repository.PairingLikeRepository;
import com.pairing.pairing.repository.PairingRepository;
import com.pairing.post.domain.Post;
import com.pairing.post.repository.PostRepository;
import com.pairing.support.ApiTestSupport;
import com.pairing.user.domain.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AdminContentApiTest extends ApiTestSupport {

    @Autowired PostRepository postRepository;
    @Autowired CommentRepository commentRepository;
    @Autowired DrinkRepository drinkRepository;
    @Autowired FoodRepository foodRepository;
    @Autowired PairingRepository pairingRepository;
    @Autowired PairingLikeRepository pairingLikeRepository;

    private Post newPost(User writer) {
        return postRepository.save(Post.ofMember(writer, "제목", "내용", null, null, "127.0.0.1"));
    }

    private void upVote(Post post, User voter) throws Exception {
        mockMvc.perform(post("/api/posts/{id}/votes", post.getId()).header("Authorization", bearer(voter))
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("type", "UP"))))
                .andExpect(status().isOk());
    }

    @Test
    void 관리자가_해제한_개념글은_추천이_늘어도_다시_자동_등록되지_않는다() throws Exception {
        User admin = createAdmin("admin");
        User writer = createUser("writer", "작성자");
        Post post = newPost(writer);
        List<User> voters = new ArrayList<>();
        for (int i = 0; i < Post.BEST_THRESHOLD + 2; i++) {
            voters.add(createUser("v" + i, "투표" + i));
        }
        for (int i = 0; i < Post.BEST_THRESHOLD; i++) {
            upVote(post, voters.get(i));
        }
        assertThat(postRepository.findById(post.getId()).orElseThrow().isBest()).isTrue();

        mockMvc.perform(patch("/api/admin/posts/{id}/best", post.getId()).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("best", false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.best").value(false));

        mockMvc.perform(post("/api/posts/{id}/votes", post.getId()).header("Authorization", bearer(voters.get(Post.BEST_THRESHOLD)))
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("type", "UP"))))
                .andExpect(jsonPath("$.data.upCount").value(Post.BEST_THRESHOLD + 1))
                .andExpect(jsonPath("$.data.best").value(false))
                .andExpect(jsonPath("$.data.becameBest").value(false));

        mockMvc.perform(patch("/api/admin/posts/{id}/best", post.getId()).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("best", true))))
                .andExpect(jsonPath("$.data.best").value(true));
        mockMvc.perform(get("/api/posts").param("best", "true"))
                .andExpect(jsonPath("$.data.totalElements").value(1));
    }

    @Test
    void 관리자는_글과_댓글을_삭제할_수_있다() throws Exception {
        User admin = createAdmin("admin");
        User writer = createUser("writer", "작성자");
        Post post = newPost(writer);
        Comment comment = commentRepository.save(new Comment(post, writer, "댓글"));
        Post other = newPost(writer);

        mockMvc.perform(delete("/api/admin/comments/{id}", comment.getId()).header("Authorization", bearer(admin)))
                .andExpect(status().isOk());
        assertThat(commentRepository.findById(comment.getId())).isEmpty();

        commentRepository.save(new Comment(other, writer, "남은 댓글"));
        mockMvc.perform(delete("/api/admin/posts/{id}", other.getId()).header("Authorization", bearer(admin)))
                .andExpect(status().isOk());
        assertThat(postRepository.findById(other.getId())).isEmpty();

        mockMvc.perform(delete("/api/admin/posts/{id}", post.getId()).header("Authorization", bearer(writer)))
                .andExpect(status().isForbidden());
    }

    @Test
    void 조합을_삭제하면_좋아요도_함께_지워진다() throws Exception {
        User admin = createAdmin("admin");
        User user = createUser("user", "회원");
        Drink drink = drinkRepository.save(Drink.builder().name("소주").build());
        Food food = foodRepository.save(Food.builder().name("이상한 조합").build());
        Pairing pairing = pairingRepository.save(Pairing.builder().drink(drink).food(food).build());
        pairingLikeRepository.save(new PairingLike(pairing, user));

        mockMvc.perform(delete("/api/admin/pairings/{id}", pairing.getId()).header("Authorization", bearer(admin)))
                .andExpect(status().isOk());

        assertThat(pairingRepository.findById(pairing.getId())).isEmpty();
        assertThat(pairingLikeRepository.count()).isZero();

        mockMvc.perform(delete("/api/admin/pairings/{id}", pairing.getId()).header("Authorization", bearer(admin)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("A002"));
    }
}
