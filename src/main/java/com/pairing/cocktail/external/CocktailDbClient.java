package com.pairing.cocktail.external;

import java.util.List;

/** TheCocktailDB (https://www.thecocktaildb.com) 조회 */
public interface CocktailDbClient {

    /** 이름 첫 글자로 칵테일 검색 (없으면 빈 목록) */
    List<CocktailDbDrink> searchByFirstLetter(char letter);
}
