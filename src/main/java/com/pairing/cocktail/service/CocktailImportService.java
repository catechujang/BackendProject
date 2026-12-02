package com.pairing.cocktail.service;

import com.pairing.cocktail.dto.CocktailImportResult;
import com.pairing.cocktail.external.CocktailDbClient;
import com.pairing.cocktail.external.CocktailDbDrink;
import com.pairing.global.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * TheCocktailDB → DB 적재 (docs/DECISIONS.md C2~C4)
 *  - 첫 글자(a~z, 0~9)별로 조회해 external_id 가 없는 칵테일만 저장
 *  - 칵테일 1개 = 트랜잭션 1개 (중간에 실패해도 앞에서 저장한 것은 유지, 다시 실행하면 이어서 적재)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CocktailImportService {

    public static final String ALL_LETTERS = "abcdefghijklmnopqrstuvwxyz0123456789";

    private final CocktailDbClient client;
    private final CocktailImportWriter writer;

    public CocktailImportResult importByLetters(String letters) {
        String targets = (letters == null || letters.isBlank()) ? ALL_LETTERS : letters.toLowerCase();
        int fetched = 0, created = 0, skipped = 0;
        List<String> failed = new ArrayList<>();

        for (char letter : targets.chars().distinct().mapToObj(c -> (char) c).toList()) {
            if (ALL_LETTERS.indexOf(letter) < 0) {
                continue;
            }
            List<CocktailDbDrink> drinks;
            try {
                drinks = client.searchByFirstLetter(letter);
            } catch (BusinessException e) {
                failed.add(String.valueOf(letter));
                continue;
            }
            fetched += drinks.size();
            for (CocktailDbDrink drink : drinks) {
                if (writer.saveIfAbsent(drink)) {
                    created++;
                } else {
                    skipped++;
                }
            }
        }
        log.info("TheCocktailDB 적재: 조회 {}, 저장 {}, 건너뜀 {}, 실패 글자 {}", fetched, created, skipped, failed);
        return new CocktailImportResult(fetched, created, skipped, failed);
    }
}
