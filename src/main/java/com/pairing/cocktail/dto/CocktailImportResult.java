package com.pairing.cocktail.dto;

import java.util.List;

/**
 * TheCocktailDB 적재 결과
 *
 * @param fetched       TheCocktailDB 에서 받은 칵테일 수
 * @param created       새로 저장한 칵테일 수
 * @param skipped       이미 있어서 건너뛴 수 (external_id 기준)
 * @param failedLetters 호출에 실패한 첫 글자 (다시 실행하면 그 글자만 다시 시도하면 됨)
 */
public record CocktailImportResult(int fetched, int created, int skipped, List<String> failedLetters) {
}
