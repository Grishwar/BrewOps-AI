
package com.brewops.backend.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.brewops.backend.entity.Recipe;

@Repository
public interface RecipeRepository
        extends JpaRepository<Recipe, Long> {

    // Find recipe using product ID
    Optional<Recipe> findByProduct_Id(Long productId);

    // Check whether a recipe already exists for a product
    boolean existsByProduct_Id(Long productId);
}
