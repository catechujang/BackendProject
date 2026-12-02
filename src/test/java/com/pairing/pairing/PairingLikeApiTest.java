package com.pairing.pairing;

import com.pairing.drink.domain.Drink;
import com.pairing.drink.repository.DrinkRepository;
import com.pairing.food.domain.Food;
import com.pairing.food.repository.FoodRepository;
import com.pairing.pairing.domain.Pairing;
import com.pairing.pairing.domain.PairingSource;
import com.pairing.pairing.repository.PairingRepository;
import com.pairing.support.ApiTestSupport;
import com.pairing.user.domain.User;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.util.Map;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class PairingLikeApiTest extends ApiTestSupport {

    @Autowired DrinkRepository drinkRepository;
    @Autowired FoodRepository foodRepository;
    @Autowired PairingRepository pairingRepository;
    @Autowired EntityManager em;

    Pairing sojuPork;
    Pairing beerChicken;
    Pairing wineCheese;

    @BeforeEach
    void setUp() {
        sojuPork = pairing("소주", "삼겹살");
        beerChicken = pairing("맥주", "치킨");
        wineCheese = pairing("와인", "치즈");
    }

    private Pairing pairing(String drinkName, String foodName) {
        Drink drink = drinkRepository.save(Drink.builder().name(drinkName).category(drinkName).build());
        Food food = foodRepository.save(Food.builder().name(foodName).category("안주").build());
        return pairingRepository.save(Pairing.builder().drink(drink).food(food)
                .source(PairingSource.AI).reason(drinkName + "와 " + foodName).build());
    }

    private void like(Pairing p, User u) throws Exception {
        mockMvc.perform(post("/api/pairings/{id}/likes", p.getId()).header("Authorization", bearer(u)))
                .andExpect(status().isOk());
    }

    @Test
    void 좋아요하고_취소하면_좋아요수가_바뀐다() throws Exception {
        User user = createUser("u1", "회원1");

        mockMvc.perform(post("/api/pairings/{id}/likes", sojuPork.getId()).header("Authorization", bearer(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.liked").value(true))
                .andExpect(jsonPath("$.data.likeCount").value(1));

        mockMvc.perform(get("/api/pairings/{id}", sojuPork.getId()).header("Authorization", bearer(user)))
                .andExpect(jsonPath("$.data.liked").value(true))
                .andExpect(jsonPath("$.data.likeCount").value(1))
                .andExpect(jsonPath("$.data.drinkName").value("소주"));

        mockMvc.perform(delete("/api/pairings/{id}/likes", sojuPork.getId()).header("Authorization", bearer(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.liked").value(false))
                .andExpect(jsonPath("$.data.likeCount").value(0));
    }

    @Test
    void 중복_좋아요는_409_좋아요_안한_취소는_404() throws Exception {
        User user = createUser("u1", "회원1");
        like(sojuPork, user);

        mockMvc.perform(post("/api/pairings/{id}/likes", sojuPork.getId()).header("Authorization", bearer(user)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("A003"));
        mockMvc.perform(delete("/api/pairings/{id}/likes", beerChicken.getId()).header("Authorization", bearer(user)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("A006"));
        mockMvc.perform(post("/api/pairings/{id}/likes", 99999).header("Authorization", bearer(user)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("A002"));
    }

    @Test
    void 비회원은_좋아요할_수_없다() throws Exception {
        mockMvc.perform(post("/api/pairings/{id}/likes", sojuPork.getId()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void 전체_랭킹은_좋아요_많은_순이고_0개는_제외() throws Exception {
        User a = createUser("a", "에이");
        User b = createUser("b", "비");
        like(beerChicken, a);
        like(beerChicken, b);
        like(sojuPork, a);

        mockMvc.perform(get("/api/pairings/ranking").header("Authorization", bearer(b)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(2)))
                .andExpect(jsonPath("$.data[0].rank").value(1))
                .andExpect(jsonPath("$.data[0].pairing.foodName").value("치킨"))
                .andExpect(jsonPath("$.data[0].periodLikes").value(2))
                .andExpect(jsonPath("$.data[0].pairing.liked").value(true))
                .andExpect(jsonPath("$.data[1].pairing.foodName").value("삼겹살"))
                .andExpect(jsonPath("$.data[1].pairing.liked").value(false));

        mockMvc.perform(get("/api/pairings/ranking").param("size", "1"))
                .andExpect(jsonPath("$.data", hasSize(1)));
    }

    @Test
    void 주간_랭킹은_최근_7일_좋아요만_센다() throws Exception {
        User a = createUser("a", "에이");
        User b = createUser("b", "비");
        User c = createUser("c", "씨");
        like(sojuPork, a);
        like(sojuPork, b);
        like(sojuPork, c);
        like(wineCheese, a);
        // 소주-삼겹살 좋아요 3개는 모두 8일 전에 받은 것으로 변경
        em.createNativeQuery("update pairing_like set created_at = :t where pairing_id = :id")
                .setParameter("t", java.time.LocalDateTime.now().minusDays(8))
                .setParameter("id", sojuPork.getId())
                .executeUpdate();

        mockMvc.perform(get("/api/pairings/ranking").param("period", "week"))
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].pairing.foodName").value("치즈"))
                .andExpect(jsonPath("$.data[0].periodLikes").value(1));

        mockMvc.perform(get("/api/pairings/ranking").param("period", "all"))
                .andExpect(jsonPath("$.data[0].pairing.foodName").value("삼겹살"))
                .andExpect(jsonPath("$.data[0].periodLikes").value(3));

        mockMvc.perform(get("/api/pairings/ranking").param("period", "month"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("A007"));
    }

    @Test
    void 마이페이지_좋아요한_조합은_최근_순() throws Exception {
        User user = createUser("u1", "회원1");
        like(sojuPork, user);
        like(wineCheese, user);

        mockMvc.perform(get("/api/users/me/likes").header("Authorization", bearer(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(2))
                .andExpect(jsonPath("$.data.content[0].pairing.foodName").value("치즈"))
                .andExpect(jsonPath("$.data.content[0].pairing.liked").value(true))
                .andExpect(jsonPath("$.data.content[0].likedAt").exists())
                .andExpect(jsonPath("$.data.content[1].pairing.foodName").value("삼겹살"));

        mockMvc.perform(get("/api/users/me/likes")).andExpect(status().isUnauthorized());
    }

    @Test
    void 메인은_비회원도_볼_수_있고_랭킹과_글을_한번에_준다() throws Exception {
        User user = createUser("u1", "회원1");
        like(beerChicken, user);
        mockMvc.perform(post("/api/posts").header("Authorization", bearer(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("title", "첫 글", "content", "내용"))))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/main"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.topPairings", hasSize(1)))
                .andExpect(jsonPath("$.data.topPairings[0].pairing.drinkName").value("맥주"))
                .andExpect(jsonPath("$.data.weeklyPairings", hasSize(1)))
                .andExpect(jsonPath("$.data.bestPosts", hasSize(0)))
                .andExpect(jsonPath("$.data.recentPosts", hasSize(1)))
                .andExpect(jsonPath("$.data.recentPosts[0].title").value("첫 글"));
    }
}
