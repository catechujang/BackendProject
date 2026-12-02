package com.pairing.cocktail;

import com.pairing.ai.AiPairingClient;
import com.pairing.ai.AiPairingClient.Recommendation;
import com.pairing.ai.AiPairingClient.Recommendations;
import com.pairing.cocktail.domain.Cocktail;
import com.pairing.cocktail.domain.Ingredient;
import com.pairing.cocktail.repository.CocktailPairingRepository;
import com.pairing.cocktail.repository.CocktailRepository;
import com.pairing.cocktail.repository.IngredientRepository;
import com.pairing.support.ApiTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.LongStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class CocktailApiTest extends ApiTestSupport {

    @MockBean AiPairingClient aiClient;
    @Autowired CocktailRepository cocktailRepository;
    @Autowired IngredientRepository ingredientRepository;
    @Autowired CocktailPairingRepository cocktailPairingRepository;

    Ingredient rum, lime, mint, gin, tonic;
    Cocktail mojito, ginTonic, daiquiri;

    @BeforeEach
    void setUp() {
        rum = ingredientRepository.save(new Ingredient("Light rum", "베이스 술"));
        lime = ingredientRepository.save(new Ingredient("Lime", "과일"));
        mint = ingredientRepository.save(new Ingredient("Mint", "허브"));
        gin = ingredientRepository.save(new Ingredient("Gin", "베이스 술"));
        tonic = ingredientRepository.save(new Ingredient("Tonic water", "음료"));

        mojito = cocktail("Mojito", rum, lime, mint);
        ginTonic = cocktail("Gin Tonic", gin, tonic, lime);
        daiquiri = cocktail("Daiquiri", rum, lime);
    }

    private Cocktail cocktail(String name, Ingredient... ingredients) {
        Cocktail c = Cocktail.builder().name(name).glass("Highball glass").instructions(name + " recipe").build();
        for (Ingredient i : ingredients) {
            c.addIngredient(i, "30 ml");
        }
        return cocktailRepository.save(c);
    }

    @Test
    void 목록은_이름순이고_이름으로_검색한다() throws Exception {
        mockMvc.perform(get("/api/cocktails"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(3))
                .andExpect(jsonPath("$.data.content[0].name").value("Daiquiri"))
                .andExpect(jsonPath("$.data.content[1].name").value("Gin Tonic"))
                .andExpect(jsonPath("$.data.content[2].name").value("Mojito"));

        mockMvc.perform(get("/api/cocktails").param("keyword", "moj"))
                .andExpect(jsonPath("$.data.content", hasSize(1)))
                .andExpect(jsonPath("$.data.content[0].name").value("Mojito"));
    }

    @Test
    void 상세는_재료와_용량을_준다() throws Exception {
        mockMvc.perform(get("/api/cocktails/{id}", mojito.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Mojito"))
                .andExpect(jsonPath("$.data.instructions").value("Mojito recipe"))
                .andExpect(jsonPath("$.data.ingredients", hasSize(3)))
                .andExpect(jsonPath("$.data.ingredients[0].name").value("Light rum"))
                .andExpect(jsonPath("$.data.ingredients[0].type").value("베이스 술"))
                .andExpect(jsonPath("$.data.ingredients[0].amount").value("30 ml"));

        mockMvc.perform(get("/api/cocktails/{id}", 99999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("K001"));
    }

    @Test
    void 재료_목록은_이름순이고_검색된다() throws Exception {
        mockMvc.perform(get("/api/ingredients"))
                .andExpect(jsonPath("$.data", hasSize(5)))
                .andExpect(jsonPath("$.data[0].name").value("Gin"));
        mockMvc.perform(get("/api/ingredients").param("keyword", "LI"))
                .andExpect(jsonPath("$.data[*].name", org.hamcrest.Matchers.contains("Light rum", "Lime")));
    }

    @Test
    void 보유_재료로_만들_수_있는_칵테일만_찾는다() throws Exception {
        mockMvc.perform(get("/api/cocktails/makeable").param("ingredientIds", rum.getId() + "," + lime.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].name").value("Daiquiri"));

        mockMvc.perform(get("/api/cocktails/makeable")
                        .param("ingredientIds", rum.getId() + "," + lime.getId() + "," + mint.getId() + "," + gin.getId()))
                .andExpect(jsonPath("$.data[*].name", org.hamcrest.Matchers.contains("Daiquiri", "Mojito")));

        mockMvc.perform(get("/api/cocktails/makeable"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(0)));
    }

    @Test
    void 재료를_50개_넘게_고르면_400() throws Exception {
        String ids = LongStream.rangeClosed(1, 51).mapToObj(String::valueOf).collect(Collectors.joining(","));
        mockMvc.perform(get("/api/cocktails/makeable").param("ingredientIds", ids))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("K003"));
    }

    @Test
    void AI_안주_추천은_재료를_함께_보내고_결과를_저장해_재사용한다() throws Exception {
        given(aiClient.recommendFoodsForCocktail(anyString(), anyList())).willReturn(new Recommendations(null, List.of(
                new Recommendation("나초", "스낵", "라임의 산미와 짭짤함이 어울림"),
                new Recommendation("Mojito", "칵테일", "칵테일 이름과 같음 → 제외"),
                new Recommendation("새우 타코", "멕시칸", "상큼한 민트와 해산물"))));

        mockMvc.perform(get("/api/cocktails/{id}/food-recommendations", mojito.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.cocktailName").value("Mojito"))
                .andExpect(jsonPath("$.data.fromCache").value(false))
                .andExpect(jsonPath("$.data.foods", hasSize(2)))
                .andExpect(jsonPath("$.data.foods[0].foodName").value("나초"))
                .andExpect(jsonPath("$.data.foods[0].foodCategory").value("스낵"));

        mockMvc.perform(get("/api/cocktails/{id}/food-recommendations", mojito.getId()))
                .andExpect(jsonPath("$.data.fromCache").value(true))
                .andExpect(jsonPath("$.data.foods", hasSize(2)))
                .andExpect(jsonPath("$.data.foods[1].reason").value("상큼한 민트와 해산물"));

        verify(aiClient, times(1)).recommendFoodsForCocktail(eq("Mojito"), eq(List.of("Light rum", "Lime", "Mint")));
        assertThat(cocktailPairingRepository.count()).isEqualTo(2);
    }

    @Test
    void 샘플_응답은_저장하지_않는다() throws Exception {
        given(aiClient.isSample()).willReturn(true);
        given(aiClient.recommendFoodsForCocktail(anyString(), anyList())).willReturn(new Recommendations(null, List.of(
                new Recommendation("나초", "스낵", "샘플"))));

        mockMvc.perform(get("/api/cocktails/{id}/food-recommendations", ginTonic.getId()))
                .andExpect(jsonPath("$.data.sample").value(true))
                .andExpect(jsonPath("$.data.foods", hasSize(1)));

        assertThat(cocktailPairingRepository.count()).isZero();
    }

    @Test
    void 없는_칵테일의_안주_추천은_404() throws Exception {
        mockMvc.perform(get("/api/cocktails/{id}/food-recommendations", 99999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("K001"));
    }
}
