package com.pairing.cocktail;

import com.pairing.cocktail.domain.Cocktail;
import com.pairing.cocktail.external.CocktailDbClient;
import com.pairing.cocktail.external.CocktailDbDrink;
import com.pairing.cocktail.external.CocktailDbDrink.IngredientLine;
import com.pairing.cocktail.repository.CocktailRepository;
import com.pairing.cocktail.repository.IngredientRepository;
import com.pairing.global.exception.BusinessException;
import com.pairing.global.exception.ErrorCode;
import com.pairing.support.ApiTestSupport;
import com.pairing.user.domain.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyChar;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** TheCocktailDB 적재 - 외부 API 는 가짜(MockBean)로 대체 */
class CocktailImportTest extends ApiTestSupport {

    @MockBean CocktailDbClient client;
    @Autowired CocktailRepository cocktailRepository;
    @Autowired IngredientRepository ingredientRepository;

    private static CocktailDbDrink drink(String id, String name, IngredientLine... lines) {
        return new CocktailDbDrink(id, name, "Cocktail glass", name + " instructions",
                "https://img/" + id + ".jpg", List.of(lines));
    }

    @Test
    void 관리자가_적재하면_칵테일과_재료가_저장되고_다시_실행하면_건너뛴다() throws Exception {
        User admin = createAdmin("admin");
        given(client.searchByFirstLetter(anyChar())).willReturn(List.of());
        given(client.searchByFirstLetter('a')).willReturn(List.of(
                drink("11007", "Margarita",
                        new IngredientLine("Tequila", "1 1/2 oz"),
                        new IngredientLine("Lime juice", "1 oz"),
                        new IngredientLine("Salt", null)),
                drink("11000", "Mojito",
                        new IngredientLine("Light rum", "2-3 oz"),
                        new IngredientLine("Lime Juice", "1"),      // 대소문자만 다른 재료 → 같은 재료로 취급
                        new IngredientLine("Light rum", "extra"))));  // 같은 칵테일에 재료 중복 → 한 번만
        given(client.searchByFirstLetter('b')).willThrow(new BusinessException(ErrorCode.COCKTAIL_DB_ERROR));

        mockMvc.perform(post("/api/admin/cocktails/import").param("letters", "ab").header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fetched").value(2))
                .andExpect(jsonPath("$.data.created").value(2))
                .andExpect(jsonPath("$.data.skipped").value(0))
                .andExpect(jsonPath("$.data.failedLetters[0]").value("b"));

        assertThat(ingredientRepository.count()).isEqualTo(4);   // Tequila, Lime juice, Salt, Light rum
        Cocktail mojito = cocktailRepository.findDetailById(
                cocktailRepository.findByNameContainingIgnoreCase("Mojito", org.springframework.data.domain.Pageable.unpaged())
                        .getContent().get(0).getId()).orElseThrow();
        assertThat(mojito.getIngredients()).hasSize(2);
        assertThat(mojito.getAbv()).isNull();
        assertThat(mojito.getExternalId()).isEqualTo("11000");

        mockMvc.perform(post("/api/admin/cocktails/import").param("letters", "a").header("Authorization", bearer(admin)))
                .andExpect(jsonPath("$.data.created").value(0))
                .andExpect(jsonPath("$.data.skipped").value(2));
        assertThat(cocktailRepository.count()).isEqualTo(2);
    }

    @Test
    void 일반_회원과_비회원은_적재할_수_없다() throws Exception {
        User user = createUser("user", "회원");
        mockMvc.perform(post("/api/admin/cocktails/import").header("Authorization", bearer(user)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/admin/cocktails/import"))
                .andExpect(status().isUnauthorized());
    }
}
