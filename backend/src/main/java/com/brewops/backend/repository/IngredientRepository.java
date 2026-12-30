
package com.brewops.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.brewops.backend.entity.Ingredient;

@Repository
public interface IngredientRepository
        extends JpaRepository<Ingredient, Long> {

    // Find ingredient using its unique code
    Optional<Ingredient> findByIngredientCode(String ingredientCode);

    // Check whether ingredient code already exists
    boolean existsByIngredientCode(String ingredientCode);

    // Find ingredients by name
    List<Ingredient> findByIngredientNameContainingIgnoreCase(
            String ingredientName
    );

    // Find all active ingredients
    List<Ingredient> findByActiveTrue();
}
