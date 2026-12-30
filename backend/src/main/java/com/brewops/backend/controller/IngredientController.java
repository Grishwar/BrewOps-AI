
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.brewops.backend.dto.IngredientRequest;
import com.brewops.backend.dto.IngredientResponse;
import com.brewops.backend.service.IngredientService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/ingredients")
public class IngredientController {

    private final IngredientService ingredientService;

    public IngredientController(IngredientService ingredientService) {
        this.ingredientService = ingredientService;
    }

    // 1. Create ingredient
    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<IngredientResponse> createIngredient(
            @Valid @RequestBody IngredientRequest request) {

        IngredientResponse response =
                ingredientService.createIngredient(request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(response);
    }

    // 2. Get all ingredients
    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BRANCH_MANAGER', 'BUSINESS_ANALYST')")
    public ResponseEntity<List<IngredientResponse>> getAllIngredients() {

        return ResponseEntity.ok(
                ingredientService.getAllIngredients()
        );
    }

    // 3. Get ingredient by ID
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BRANCH_MANAGER', 'BUSINESS_ANALYST')")
    public ResponseEntity<IngredientResponse> getIngredientById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                ingredientService.getIngredientById(id)
        );
    }

    // 4. Search ingredients by name
    @GetMapping("/search")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BRANCH_MANAGER', 'BUSINESS_ANALYST')")
    public ResponseEntity<List<IngredientResponse>> searchIngredients(
            @RequestParam String name) {

        return ResponseEntity.ok(
                ingredientService.searchIngredients(name)
        );
    }

    // 5. Get active ingredients
    @GetMapping("/active")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BRANCH_MANAGER', 'STAFF', 'BUSINESS_ANALYST')")
    public ResponseEntity<List<IngredientResponse>> getActiveIngredients() {

        return ResponseEntity.ok(
                ingredientService.getActiveIngredients()
        );
    }

    // 6. Update ingredient
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<IngredientResponse> updateIngredient(
            @PathVariable Long id,
            @Valid @RequestBody IngredientRequest request) {

        return ResponseEntity.ok(
                ingredientService.updateIngredient(id, request)
        );
    }

    // 7. Deactivate ingredient
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<String> deactivateIngredient(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                ingredientService.deactivateIngredient(id)
        );
    }
}
