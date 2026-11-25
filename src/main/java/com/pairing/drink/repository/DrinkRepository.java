package com.pairing.drink.repository;

import com.pairing.drink.domain.Drink;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DrinkRepository extends JpaRepository<Drink, Long> {

    Optional<Drink> findByName(String name);
}
