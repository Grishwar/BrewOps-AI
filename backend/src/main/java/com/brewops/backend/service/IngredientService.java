
package com.brewops.backend.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.brewops.backend.dto.IngredientRequest;
import com.brewops.backend.dto.IngredientResponse;
import com.brewops.backend.entity.Ingredient;
import com.brewops.backend.exception.ResourceNotFoundException;
import com.brewops.backend.repository.IngredientRepository;

@Service
public class IngredientService {

    private final IngredientRepository ingredientRepository;

    public IngredientService(
            IngredientRepository ingredientRepository) {
        this.ingredientRepository = ingredientRepository;
    }

    // 1. Create ingredient
    public IngredientResponse createIngredient(
            IngredientRequest request) {

        String ingredientCode = request.getIngredientCode()
                .trim().toUpperCase();

        if (ingredientRepository.existsByIngredientCode(
                ingredientCode)) {
            throw new RuntimeException(
                    "Ingredient code already exists"
            );
        }

        Ingredient ingredient = new Ingredient();

        ingredient.setIngredientName(
                request.getIngredientName().trim()
        );
        ingredient.setIngredientCode(ingredientCode);
        ingredient.setUnit(request.getUnit().trim().toUpperCase());
        ingredient.setDescription(request.getDescription());
        ingredient.setActive(true);

        Ingredient savedIngredient =
                ingredientRepository.save(ingredient);

        return convertToResponse(savedIngredient);
    }

    // 2. Get all ingredients
    public List<IngredientResponse> getAllIngredients() {

        return ingredientRepository.findAll()
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    // 3. Get ingredient by ID
    public IngredientResponse getIngredientById(Long id) {

        Ingredient ingredient = ingredientRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Ingredient not found with ID: " + id
                        ));

        return convertToResponse(ingredient);
    }

    // 4. Search ingredients by name
    public List<IngredientResponse> searchIngredients(
            String name) {

        return ingredientRepository
                .findByIngredientNameContainingIgnoreCase(name)
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    // 5. Get active ingredients
    public List<IngredientResponse> getActiveIngredients() {

        return ingredientRepository.findByActiveTrue()
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    // 6. Update ingredient
    public IngredientResponse updateIngredient(
            Long id, IngredientRequest request) {

        Ingredient ingredient = ingredientRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Ingredient not found with ID: " + id
                        ));

        String ingredientCode = request.getIngredientCode()
                .trim().toUpperCase();

        if (!ingredient.getIngredientCode().equals(ingredientCode)
                && ingredientRepository.existsByIngredientCode(
                        ingredientCode)) {

            throw new RuntimeException(
                    "Ingredient code already exists"
            );
        }

        ingredient.setIngredientName(
                request.getIngredientName().trim()
        );
        ingredient.setIngredientCode(ingredientCode);
        ingredient.setUnit(request.getUnit().trim().toUpperCase());
        ingredient.setDescription(request.getDescription());

        Ingredient updatedIngredient =
                ingredientRepository.save(ingredient);

        return convertToResponse(updatedIngredient);
    }

    // 7. Deactivate ingredient (soft delete)
    public String deactivateIngredient(Long id) {

        Ingredient ingredient = ingredientRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Ingredient not found with ID: " + id
                        ));

        if (!ingredient.isActive()) {
            throw new RuntimeException(
                    "Ingredient is already inactive"
            );
        }

        ingredient.setActive(false);

        ingredientRepository.save(ingredient);

        return "Ingredient deactivated successfully";
    }

    // Convert Entity to Response DTO
    private IngredientResponse convertToResponse(
            Ingredient ingredient) {

        return new IngredientResponse(
                ingredient.getId(),
                ingredient.getIngredientName(),
                ingredient.getIngredientCode(),
                ingredient.getUnit(),
                ingredient.getDescription(),
                ingredient.isActive(),
                ingredient.getCreatedAt(),
                ingredient.getUpdatedAt()
        );
    }
}
