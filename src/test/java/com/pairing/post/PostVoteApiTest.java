package com.pairing.post;

import com.pairing.post.domain.Post;
import com.pairing.post.repository.PostRepository;
import com.pairing.post.repository.PostVoteRepository;
import com.pairing.support.ApiTestSupport;
import com.pairing.user.domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class PostVoteApiTest extends ApiTestSupport {

    @Autowired PostRepository postRepository;
    @Autowired PostVoteRepository postVoteRepository;

    User writer;
    User voter;
    Long postId;

    @BeforeEach
    void setUp() {
        writer = createUser("writer", "작성자");
        voter = createUser("voter", "투표자");
        postId = postRepository.save(Post.ofMember(writer, "소주엔 삼겹살", "내용", "소주", "삼겹살", "1.1.1.1")).getId();
    }

    private ResultActions vote(User user, String type) throws Exception {
        var request = post("/api/posts/{id}/votes", postId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("type", type)));
        if (user != null) {
            request.header("Authorization", bearer(user));
        }
        return mockMvc.perform(request);
    }

    @Test
    void 추천하면_추천수가_오르고_내_투표가_기록된다() throws Exception {
        vote(voter, "UP")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.myVote").value("UP"))
                .andExpect(jsonPath("$.data.upCount").value(1))
                .andExpect(jsonPath("$.data.downCount").value(0))
                .andExpect(jsonPath("$.data.best").value(false))
                .andExpect(jsonPath("$.data.becameBest").value(false));

        assertThat(postVoteRepository.existsByPostIdAndUserId(postId, voter.getId())).isTrue();
    }

    @Test
    void 비추천하면_비추천수가_오른다() throws Exception {
        vote(voter, "DOWN")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.myVote").value("DOWN"))
                .andExpect(jsonPath("$.data.upCount").value(0))
                .andExpect(jsonPath("$.data.downCount").value(1));
    }

    @Test
    void 한_글에는_추천이든_비추천이든_한번만_가능하다() throws Exception {
        vote(voter, "UP").andExpect(status().isOk());

        vote(voter, "UP")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("P004"));
        vote(voter, "DOWN")
                .andExpect(status().isConflict());

        assertThat(postRepository.findById(postId).orElseThrow().getUpCount()).isEqualTo(1);
    }

    @Test
    void 본인_글에는_투표할_수_없다() throws Exception {
        vote(writer, "UP")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("P009"));
    }

    @Test
    void 비회원은_투표할_수_없다() throws Exception {
        vote(null, "UP").andExpect(status().isUnauthorized());
    }

    @Test
    void 잘못된_투표_종류는_400() throws Exception {
        vote(voter, "LIKE").andExpect(status().isBadRequest());
    }

    @Test
    void 없는_글에_투표하면_404() throws Exception {
        mockMvc.perform(post("/api/posts/{id}/votes", 99999)
                        .header("Authorization", bearer(voter))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("type", "UP"))))
                .andExpect(status().isNotFound());
    }

    @Test
    void 추천이_기준에_도달하면_개념글이_된다() throws Exception {
        for (int i = 1; i < Post.BEST_THRESHOLD; i++) {
            vote(createUser("voter" + i, "투표자" + i), "UP")
                    .andExpect(jsonPath("$.data.best").value(false));
        }

        vote(voter, "UP")
                .andExpect(jsonPath("$.data.upCount").value(Post.BEST_THRESHOLD))
                .andExpect(jsonPath("$.data.best").value(true))
                .andExpect(jsonPath("$.data.becameBest").value(true));

        // 기준을 넘긴 뒤의 추천은 becameBest = false
        vote(createUser("late", "늦은투표자"), "UP")
                .andExpect(jsonPath("$.data.best").value(true))
                .andExpect(jsonPath("$.data.becameBest").value(false));

        mockMvc.perform(get("/api/posts").param("best", "true"))
                .andExpect(jsonPath("$.data.content[0].postId").value(postId));
    }

    @Test
    void 비추천은_개념글_등록에_영향이_없다() throws Exception {
        for (int i = 0; i < Post.BEST_THRESHOLD; i++) {
            vote(createUser("down" + i, "비추" + i), "DOWN");
        }
        assertThat(postRepository.findById(postId).orElseThrow().isBest()).isFalse();
    }

    @Test
    void 상세에서_내가_누른_투표를_확인할_수_있다() throws Exception {
        vote(voter, "DOWN");

        mockMvc.perform(get("/api/posts/{id}", postId).header("Authorization", bearer(voter)))
                .andExpect(jsonPath("$.data.myVote").value("DOWN"));
        mockMvc.perform(get("/api/posts/{id}", postId).header("Authorization", bearer(writer)))
                .andExpect(jsonPath("$.data.myVote").value(nullValue()));
        mockMvc.perform(get("/api/posts/{id}", postId))
                .andExpect(jsonPath("$.data.myVote").value(nullValue()));
    }

    @Test
    void 글을_삭제하면_투표_기록도_지워진다() throws Exception {
        vote(voter, "UP");
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .delete("/api/posts/{id}", postId).header("Authorization", bearer(writer)))
                .andExpect(status().isOk());
        assertThat(postVoteRepository.existsByPostIdAndUserId(postId, voter.getId())).isFalse();
    }
}
