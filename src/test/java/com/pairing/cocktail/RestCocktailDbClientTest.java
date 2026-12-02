package com.pairing.cocktail;

import com.pairing.cocktail.external.CocktailDbDrink;
import com.pairing.cocktail.external.RestCocktailDbClient;
import com.pairing.global.exception.BusinessException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** TheCocktailDB 응답 형식 파싱 (실제 서버 대신 로컬 가짜 서버) */
class RestCocktailDbClientTest {

    private HttpServer server;
    private volatile int status = 200;
    private volatile String body;
    private volatile String query;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/search.php", ex -> {
            query = ex.getRequestURI().getQuery();
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            ex.getResponseHeaders().add("Content-Type", "application/json");
            ex.sendResponseHeaders(status, bytes.length);
            ex.getResponseBody().write(bytes);
            ex.close();
        });
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private RestCocktailDbClient client() {
        return new RestCocktailDbClient("http://127.0.0.1:" + server.getAddress().getPort());
    }

    @Test
    void 번호가_붙은_재료_필드를_목록으로_바꾼다() {
        body = """
                {"drinks":[{"idDrink":"11007","strDrink":"Margarita","strGlass":"Cocktail glass",
                  "strInstructions":"Rub the rim of the glass with the lime slice.",
                  "strDrinkThumb":"https://www.thecocktaildb.com/images/media/drink/margarita.jpg",
                  "strIngredient1":"Tequila","strMeasure1":"1 1/2 oz ",
                  "strIngredient2":"Triple sec","strMeasure2":"1/2 oz ",
                  "strIngredient3":"Salt","strMeasure3":null,
                  "strIngredient4":"","strMeasure4":"",
                  "strIngredient5":null,"strMeasure5":null}]}""";

        List<CocktailDbDrink> drinks = client().searchByFirstLetter('m');

        assertThat(query).isEqualTo("f=m");
        assertThat(drinks).hasSize(1);
        CocktailDbDrink d = drinks.get(0);
        assertThat(d.externalId()).isEqualTo("11007");
        assertThat(d.name()).isEqualTo("Margarita");
        assertThat(d.ingredients()).extracting(CocktailDbDrink.IngredientLine::name)
                .containsExactly("Tequila", "Triple sec", "Salt");
        assertThat(d.ingredients().get(0).measure()).isEqualTo("1 1/2 oz");
        assertThat(d.ingredients().get(2).measure()).isNull();
    }

    @Test
    void 결과가_없으면_빈_목록() {
        body = "{\"drinks\":null}";
        assertThat(client().searchByFirstLetter('x')).isEmpty();
    }

    @Test
    void 서버_오류면_K004() {
        status = 500;
        body = "error";
        assertThatThrownBy(() -> client().searchByFirstLetter('a'))
                .isInstanceOf(BusinessException.class);
    }
}
