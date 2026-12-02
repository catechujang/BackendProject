package com.pairing.pairing;

import com.pairing.ai.AiPairingClient;
import com.pairing.ai.AiPairingClient.Recommendation;
import com.pairing.ai.AiPairingClient.Recommendations;
import com.pairing.drink.repository.DrinkRepository;
import com.pairing.food.repository.FoodRepository;
import com.pairing.pairing.domain.PairingLike;
import com.pairing.pairing.domain.PairingSource;
import com.pairing.pairing.repository.PairingLikeRepository;
import com.pairing.pairing.repository.PairingRepository;
import com.pairing.support.ApiTestSupport;
import com.pairing.user.domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class PairingSearchApiTest extends ApiTestSupport {

    @MockBean AiPairingClient aiClient;
    @Autowired DrinkRepository drinkRepository;
    @Autowired FoodRepository foodRepository;
    @Autowired PairingRepository pairingRepository;
    @Autowired PairingLikeRepository pairingLikeRepository;

    @BeforeEach
    void setUp() {
        given(aiClient.recommendFoodsForDrink(anyString())).willReturn(new Recommendations("소주", List.of(
                new Recommendation("삼겹살", "고기", "기름진 맛을 잡아줌"),
                new Recommendation(" 삼겹살 ", "고기", "중복"),          // 정규화 후 중복 → 제거
                new Recommendation("소주", "소주", "검색어와 같음"),      // 검색어와 같음 → 제거
                new Recommendation("<script>", "기타", "규칙 위반"),     // 허용 안 되는 이름 → 제거
                new Recommendation("Nachos", "스낵", "짭짤함"))));
        given(aiClient.recommendDrinksForFood(anyString())).willReturn(new Recommendations("고기", List.of(
                new Recommendation("소주", "소주", "국룰"),
                new Recommendation("레드 와인", "와인", "탄닌이 기름을 잡아줌"))));
    }

    @Test
    void 처음_검색은_AI_호출_후_저장하고_두번째는_DB에서_응답한다() throws Exception {
        mockMvc.perform(get("/api/pairings/search").param("drink", "  소주 "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.searchType").value("DRINK"))
                .andExpect(jsonPath("$.data.keyword").value("소주"))
                .andExpect(jsonPath("$.data.category").value("소주"))
                .andExpect(jsonPath("$.data.fromCache").value(false))
                .andExpect(jsonPath("$.data.pairings", hasSize(2)))
                .andExpect(jsonPath("$.data.pairings[0].foodName").value("삼겹살"))
                .andExpect(jsonPath("$.data.pairings[0].foodCategory").value("고기"))
                .andExpect(jsonPath("$.data.pairings[0].source").value("AI"))
                .andExpect(jsonPath("$.data.pairings[0].reason").value("기름진 맛을 잡아줌"))
                .andExpect(jsonPath("$.data.pairings[1].foodName").value("nachos"));

        mockMvc.perform(get("/api/pairings/search").param("drink", "소주"))
                .andExpect(jsonPath("$.data.fromCache").value(true))
                .andExpect(jsonPath("$.data.pairings", hasSize(2)));

        verify(aiClient, times(1)).recommendFoodsForDrink("소주");
        assertThat(drinkRepository.findByName("소주").orElseThrow().isAiSearched()).isTrue();
    }

    @Test
    void 안주로_술을_찾고_기존_조합은_중복_저장하지_않는다() throws Exception {
        mockMvc.perform(get("/api/pairings/search").param("drink", "소주"));   // 소주-삼겹살 생성
        long before = pairingRepository.count();

        mockMvc.perform(get("/api/pairings/search").param("food", "삼겹살"))
                .andExpect(jsonPath("$.data.searchType").value("FOOD"))
                .andExpect(jsonPath("$.data.pairings", hasSize(2)))
                .andExpect(jsonPath("$.data.pairings[*].drinkName",
                        org.hamcrest.Matchers.containsInAnyOrder("소주", "레드 와인")));

        assertThat(pairingRepository.count()).isEqualTo(before + 1);   // 레드 와인-삼겹살만 추가
        assertThat(foodRepository.findByName("삼겹살").orElseThrow().isAiSearched()).isTrue();
    }

    @Test
    void 술이_아닌_검색어면_빈_결과이고_저장하지_않는다() throws Exception {
        given(aiClient.recommendFoodsForDrink("자동차")).willReturn(Recommendations.empty());

        mockMvc.perform(get("/api/pairings/search").param("drink", "자동차"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pairings", hasSize(0)));

        assertThat(drinkRepository.findByName("자동차")).isEmpty();
    }

    @Test
    void 검색어_검증() throws Exception {
        mockMvc.perform(get("/api/pairings/search"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("A005"));
        mockMvc.perform(get("/api/pairings/search").param("drink", "소주").param("food", "삼겹살"))
                .andExpect(jsonPath("$.error.code").value("A005"));
        mockMvc.perform(get("/api/pairings/search").param("drink", "소주; drop table"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("A004"));
        verifyNoInteractions(aiClient);
    }

    @Test
    void 샘플_응답은_저장하되_AI_검색완료로_표시하지_않는다() throws Exception {
        given(aiClient.isSample()).willReturn(true);

        mockMvc.perform(get("/api/pairings/search").param("drink", "맥주"))
                .andExpect(jsonPath("$.data.sample").value(true))
                .andExpect(jsonPath("$.data.pairings", hasSize(3)));   // 삼겹살, 소주, nachos
        mockMvc.perform(get("/api/pairings/search").param("drink", "맥주"))
                .andExpect(jsonPath("$.data.fromCache").value(false));

        verify(aiClient, times(2)).recommendFoodsForDrink("맥주");
        assertThat(drinkRepository.findByName("맥주").orElseThrow().isAiSearched()).isFalse();
    }

    @Test
    void AI_오류면_502() throws Exception {
        given(aiClient.recommendFoodsForDrink("위스키"))
                .willThrow(new com.pairing.global.exception.BusinessException(
                        com.pairing.global.exception.ErrorCode.AI_API_ERROR));

        mockMvc.perform(get("/api/pairings/search").param("drink", "위스키"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.error.code").value("A001"));
    }

    @Test
    void 로그인하면_내가_좋아요한_조합이_표시된다() throws Exception {
        User user = createUser("liker", "좋아요왕");
        mockMvc.perform(get("/api/pairings/search").param("drink", "소주"));
        var pairing = pairingRepository.findByDrinkIdWithFood(drinkRepository.findByName("소주").orElseThrow().getId()).get(0);
        pairingLikeRepository.save(new PairingLike(pairing, user));

        mockMvc.perform(get("/api/pairings/search").param("drink", "소주").header("Authorization", bearer(user)))
                .andExpect(jsonPath("$.data.pairings[0].liked").value(true))
                .andExpect(jsonPath("$.data.pairings[1].liked").value(false));
        mockMvc.perform(get("/api/pairings/search").param("drink", "소주"))
                .andExpect(jsonPath("$.data.pairings[0].liked").value(false));
    }

    @Test
    void 회원이_술안주_태그를_달면_USER_조합이_등록되고_AI가_이유를_채운다() throws Exception {
        User user = createUser("writer", "작성자");
        mockMvc.perform(post("/api/posts").header("Authorization", bearer(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("title", "제목", "content", "내용", "drinkName", "소주", "foodName", "삼겹살"))))
                .andExpect(status().isCreated());

        var drink = drinkRepository.findByName("소주").orElseThrow();
        var pairing = pairingRepository.findByDrinkIdWithFood(drink.getId()).get(0);
        assertThat(pairing.getSource()).isEqualTo(PairingSource.USER);
        assertThat(pairing.getReason()).isNull();
        assertThat(drink.isAiSearched()).isFalse();

        // 이후 AI 검색 → 같은 조합은 출처 USER 유지, 이유만 채워짐
        mockMvc.perform(get("/api/pairings/search").param("drink", "소주"))
                .andExpect(jsonPath("$.data.pairings[?(@.foodName=='삼겹살')].source").value("USER"))
                .andExpect(jsonPath("$.data.pairings[?(@.foodName=='삼겹살')].reason").value("기름진 맛을 잡아줌"));
    }

    @Test
    void 비회원_글_태그는_조합으로_등록하지_않는다() throws Exception {
        mockMvc.perform(post("/api/posts").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("title", "제목", "content", "내용", "drinkName", "막걸리", "foodName", "파전",
                                "guestName", "손님", "guestPassword", "1234"))))
                .andExpect(status().isCreated());

        assertThat(drinkRepository.findByName("막걸리")).isEmpty();
    }
}
