package com.pairing.cocktail.service;

import com.pairing.ai.AiPairingClient.Recommendation;
import com.pairing.cocktail.domain.Cocktail;
import com.pairing.cocktail.domain.CocktailPairing;
import com.pairing.cocktail.repository.CocktailPairingRepository;
import com.pairing.cocktail.repository.CocktailRepository;
import com.pairing.food.domain.Food;
import com.pairing.pairing.service.PairingWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@RequiredArgsConstructor
public class CocktailFoodWriter {

    private final CocktailRepository cocktailRepository;
    private final CocktailPairingRepository cocktailPairingRepository;
    private final PairingWriter pairingWriter;

    @Transactional
    public void save(Long cocktailId, List<Recommendation> foods) {
        Cocktail cocktail = cocktailRepository.getReferenceById(cocktailId);
        for (Recommendation r : foods) {
            Food food = pairingWriter.getOrCreateFood(r.name(), r.category());
            if (!cocktailPairingRepository.existsByCocktailIdAndFoodId(cocktailId, food.getId())) {
                cocktailPairingRepository.saveAndFlush(new CocktailPairing(cocktail, food, r.reason()));
            }
        }
    }
}
