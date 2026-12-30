
package com.brewops.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.brewops.backend.entity.RecipeIngredient;

@Repository
public interface RecipeIngredientRepository
        extends JpaRepository<RecipeIngredient, Long> {

    // Get all ingredients belonging to a recipe
    List<RecipeIngredient> findByRecipe_Id(Long recipeId);

    // Find a particular ingredient in a recipe
    Optional<RecipeIngredient> findByRecipe_IdAndIngredient_Id(
            Long recipeId,
            Long ingredientId
    );

    // Check whether ingredient already exists in a recipe
    boolean existsByRecipe_IdAndIngredient_Id(
            Long recipeId,
            Long ingredientId
    );

    // Delete all ingredient records for a recipe
    void deleteByRecipe_Id(Long recipeId);
}
