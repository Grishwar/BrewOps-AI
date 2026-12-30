
package com.brewops.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.brewops.backend.dto.RecipeRequest;
import com.brewops.backend.dto.RecipeResponse;
import com.brewops.backend.service.RecipeService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/recipes")
public class RecipeController {

    private final RecipeService recipeService;

    public RecipeController(RecipeService recipeService) {
        this.recipeService = recipeService;
    }

    // 1. Create recipe
    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<RecipeResponse> createRecipe(
            @Valid @RequestBody RecipeRequest request) {

        RecipeResponse response =
                recipeService.createRecipe(request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(response);
    }

    // 2. Get all recipes
    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BRANCH_MANAGER', 'BUSINESS_ANALYST')")
    public ResponseEntity<List<RecipeResponse>> getAllRecipes() {

        return ResponseEntity.ok(
                recipeService.getAllRecipes()
        );
    }

    // 3. Get recipe by ID
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BRANCH_MANAGER', 'BUSINESS_ANALYST')")
    public ResponseEntity<RecipeResponse> getRecipeById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                recipeService.getRecipeById(id)
        );
    }

    // 4. Get recipe by product ID
    @GetMapping("/product/{productId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BRANCH_MANAGER', 'BUSINESS_ANALYST')")
    public ResponseEntity<RecipeResponse> getRecipeByProductId(
            @PathVariable Long productId) {

        return ResponseEntity.ok(
                recipeService.getRecipeByProductId(productId)
        );
    }

    // 5. Update recipe
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<RecipeResponse> updateRecipe(
            @PathVariable Long id,
            @Valid @RequestBody RecipeRequest request) {

        return ResponseEntity.ok(
                recipeService.updateRecipe(id, request)
        );
    }

    // 6. Delete recipe
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<String> deleteRecipe(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                recipeService.deleteRecipe(id)
        );
    }
}
