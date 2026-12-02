package com.pairing.cocktail.external;

import com.fasterxml.jackson.databind.JsonNode;
import com.pairing.global.exception.BusinessException;
import com.pairing.global.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
public class RestCocktailDbClient implements CocktailDbClient {

    private final RestClient restClient;

    public RestCocktailDbClient(@Value("${cocktail-db.base-url}") String baseUrl) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5_000);
        factory.setReadTimeout(15_000);
        this.restClient = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    @Override
    public List<CocktailDbDrink> searchByFirstLetter(char letter) {
        try {
            JsonNode body = restClient.get()
                    .uri("/search.php?f={letter}", String.valueOf(letter))
                    .retrieve()
                    .body(JsonNode.class);
            List<CocktailDbDrink> result = new ArrayList<>();
            JsonNode drinks = body == null ? null : body.get("drinks");
            if (drinks != null && drinks.isArray()) {     // 결과가 없으면 "drinks": null
                drinks.forEach(d -> result.add(CocktailDbDrink.from(d)));
            }
            return result;
        } catch (RestClientException e) {
            log.warn("TheCocktailDB 호출 실패 (letter={}): {}", letter, e.getMessage());
            throw new BusinessException(ErrorCode.COCKTAIL_DB_ERROR);
        }
    }
}
