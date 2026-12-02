package com.pairing.global.config;

import com.pairing.cocktail.domain.Cocktail;
import com.pairing.cocktail.domain.Ingredient;
import com.pairing.cocktail.repository.CocktailRepository;
import com.pairing.cocktail.repository.IngredientRepository;
import com.pairing.user.domain.Role;
import com.pairing.user.domain.User;
import com.pairing.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 로컬 실행 시 테스트 계정 자동 생성 (local 프로필에서만 동작)
 *  - 관리자: admin / admin1234
 *  - 회원  : user1 / user1234
 *  - 샘플 칵테일 3개 (칵테일이 하나도 없을 때만, TheCocktailDB 적재 없이 화면 개발용 - DECISIONS C6)
 */
@Slf4j
@Component
@Profile("local")
@RequiredArgsConstructor
public class LocalDataInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final CocktailRepository cocktailRepository;
    private final IngredientRepository ingredientRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!userRepository.existsByLoginId("admin")) {
            User admin = User.builder()
                    .loginId("admin")
                    .password(passwordEncoder.encode("admin1234"))
                    .nickname("관리자")
                    .build();
            admin.changeRole(Role.ADMIN);
            userRepository.save(admin);
            log.info("[local] 관리자 계정 생성: admin / admin1234");
        }
        if (!userRepository.existsByLoginId("user1")) {
            userRepository.save(User.builder()
                    .loginId("user1")
                    .password(passwordEncoder.encode("user1234"))
                    .nickname("테스트회원")
                    .build());
            log.info("[local] 테스트 회원 생성: user1 / user1234");
        }
        if (cocktailRepository.count() == 0) {
            seedCocktails();
            log.info("[local] 샘플 칵테일 3개 생성 (전체 데이터는 POST /api/admin/cocktails/import)");
        }
    }

    private void seedCocktails() {
        Cocktail mojito = Cocktail.builder().name("Mojito").glass("Highball glass")
                .instructions("Muddle mint leaves with sugar and lime juice. Add rum and top with soda water.")
                .abv(new java.math.BigDecimal("10.0")).build();
        mojito.addIngredient(ingredient("Light rum", "베이스 술"), "45 ml");
        mojito.addIngredient(ingredient("Lime", "과일"), "1/2");
        mojito.addIngredient(ingredient("Mint", "허브"), "6 leaves");
        mojito.addIngredient(ingredient("Sugar", "기타"), "2 tsp");
        mojito.addIngredient(ingredient("Soda water", "음료"), "top");

        Cocktail margarita = Cocktail.builder().name("Margarita").glass("Cocktail glass")
                .instructions("Shake tequila, triple sec and lime juice with ice. Strain into a salt-rimmed glass.")
                .abv(new java.math.BigDecimal("25.0")).build();
        margarita.addIngredient(ingredient("Tequila", "베이스 술"), "45 ml");
        margarita.addIngredient(ingredient("Triple sec", "리큐어"), "15 ml");
        margarita.addIngredient(ingredient("Lime", "과일"), "30 ml");
        margarita.addIngredient(ingredient("Salt", "기타"), "rim");

        Cocktail ginTonic = Cocktail.builder().name("Gin Tonic").glass("Highball glass")
                .instructions("Pour gin over ice and top with tonic water. Garnish with lime.")
                .abv(new java.math.BigDecimal("12.0")).build();
        ginTonic.addIngredient(ingredient("Gin", "베이스 술"), "45 ml");
        ginTonic.addIngredient(ingredient("Tonic water", "음료"), "120 ml");
        ginTonic.addIngredient(ingredient("Lime", "과일"), "1 wedge");

        cocktailRepository.saveAll(java.util.List.of(mojito, margarita, ginTonic));
    }

    private Ingredient ingredient(String name, String type) {
        return ingredientRepository.findByName(name)
                .orElseGet(() -> ingredientRepository.save(new Ingredient(name, type)));
    }
}
