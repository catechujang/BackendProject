package com.pairing.admin;

import com.pairing.cocktail.domain.Ingredient;
import com.pairing.cocktail.repository.CocktailRepository;
import com.pairing.cocktail.repository.IngredientRepository;
import com.pairing.support.ApiTestSupport;
import com.pairing.user.domain.User;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AdminCocktailApiTest extends ApiTestSupport {

    @Autowired CocktailRepository cocktailRepository;
    @Autowired IngredientRepository ingredientRepository;

    User admin;
    Ingredient gin, tonic, lime;

    @BeforeEach
    void setUp() {
        admin = createAdmin("admin");
        gin = ingredientRepository.save(new Ingredient("Gin", "베이스 술"));
        tonic = ingredientRepository.save(new Ingredient("Tonic water", "음료"));
        lime = ingredientRepository.save(new Ingredient("Lime", "과일"));
    }

    private Map<String, Object> cocktailBody(String name, List<Map<String, Object>> items) {
        return Map.of("name", name, "abv", 12.5, "glass", "Highball glass",
                "instructions", "Build over ice.", "ingredients", items);
    }

    private Long createCocktail() throws Exception {
        String res = mockMvc.perform(post("/api/admin/cocktails").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(cocktailBody("Gin Tonic", List.of(
                                Map.of("ingredientId", gin.getId(), "amount", "45 ml"),
                                Map.of("ingredientId", tonic.getId(), "amount", "120 ml"))))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.abv").value(12.5))
                .andExpect(jsonPath("$.data.ingredients", hasSize(2)))
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(res, "$.data.cocktailId")).longValue();
    }

    @Test
    void 칵테일을_등록_수정_삭제한다() throws Exception {
        Long id = createCocktail();

        // 수정: 재료 목록 통째로 교체 (gin 유지, tonic 제거, lime 추가)
        mockMvc.perform(put("/api/admin/cocktails/{id}", id).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(cocktailBody("Gin Lime", List.of(
                                Map.of("ingredientId", gin.getId(), "amount", "50 ml"),
                                Map.of("ingredientId", lime.getId(), "amount", "1 wedge"))))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Gin Lime"))
                .andExpect(jsonPath("$.data.ingredients[*].name", org.hamcrest.Matchers.contains("Gin", "Lime")))
                .andExpect(jsonPath("$.data.ingredients[0].amount").value("50 ml"));

        mockMvc.perform(get("/api/cocktails/{id}", id))
                .andExpect(jsonPath("$.data.ingredients", hasSize(2)));

        mockMvc.perform(delete("/api/admin/cocktails/{id}", id).header("Authorization", bearer(admin)))
                .andExpect(status().isOk());
        assertThat(cocktailRepository.findById(id)).isEmpty();
    }

    @Test
    void 칵테일_요청_검증() throws Exception {
        mockMvc.perform(post("/api/admin/cocktails").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(cocktailBody("Double Gin", List.of(
                                Map.of("ingredientId", gin.getId()), Map.of("ingredientId", gin.getId()))))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("K007"));

        mockMvc.perform(post("/api/admin/cocktails").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(cocktailBody("Ghost", List.of(Map.of("ingredientId", 99999))))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("K002"));

        mockMvc.perform(post("/api/admin/cocktails").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(cocktailBody("", List.of()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("C001"));

        assertThat(cocktailRepository.count()).isZero();
    }

    @Test
    void 재료_등록_수정과_중복_검사() throws Exception {
        mockMvc.perform(post("/api/admin/ingredients").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("name", "Vodka", "type", "베이스 술"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.name").value("Vodka"));

        mockMvc.perform(post("/api/admin/ingredients").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("name", "gin"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("K005"));

        mockMvc.perform(put("/api/admin/ingredients/{id}", lime.getId()).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("name", "Lime juice", "type", "주스"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.type").value("주스"));

        // 자기 자신과 같은 이름으로 수정은 허용
        mockMvc.perform(put("/api/admin/ingredients/{id}", gin.getId()).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("name", "Gin", "type", "진"))))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/admin/ingredients/{id}", gin.getId()).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("name", "VODKA"))))
                .andExpect(status().isConflict());
    }

    @Test
    void 사용_중인_재료는_삭제할_수_없다() throws Exception {
        createCocktail();

        mockMvc.perform(delete("/api/admin/ingredients/{id}", gin.getId()).header("Authorization", bearer(admin)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("K006"));

        mockMvc.perform(delete("/api/admin/ingredients/{id}", lime.getId()).header("Authorization", bearer(admin)))
                .andExpect(status().isOk());
        assertThat(ingredientRepository.findById(lime.getId())).isEmpty();
    }

    @Test
    void 일반_회원은_칵테일을_관리할_수_없다() throws Exception {
        User user = createUser("user", "회원");
        mockMvc.perform(post("/api/admin/ingredients").header("Authorization", bearer(user))
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("name", "Rum"))))
                .andExpect(status().isForbidden());
    }
}
