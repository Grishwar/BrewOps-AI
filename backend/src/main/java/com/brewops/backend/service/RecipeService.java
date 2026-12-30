
package com.brewops.backend.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.brewops.backend.dto.RecipeIngredientRequest;
import com.brewops.backend.dto.RecipeRequest;
import com.brewops.backend.dto.RecipeResponse;
import com.brewops.backend.entity.Ingredient;
import com.brewops.backend.entity.Product;
import com.brewops.backend.entity.Recipe;
import com.brewops.backend.entity.RecipeIngredient;
import com.brewops.backend.exception.ResourceNotFoundException;
import com.brewops.backend.repository.IngredientRepository;
import com.brewops.backend.repository.ProductRepository;
import com.brewops.backend.repository.RecipeIngredientRepository;
import com.brewops.backend.repository.RecipeRepository;

@Service
@Transactional
public class RecipeService {

    private final RecipeRepository recipeRepository;
    private final RecipeIngredientRepository recipeIngredientRepository;
    private final ProductRepository productRepository;
    private final IngredientRepository ingredientRepository;

    public RecipeService(
            RecipeRepository recipeRepository,
            RecipeIngredientRepository recipeIngredientRepository,
            ProductRepository productRepository,
            IngredientRepository ingredientRepository) {

        this.recipeRepository = recipeRepository;
        this.recipeIngredientRepository = recipeIngredientRepository;
        this.productRepository = productRepository;
        this.ingredientRepository = ingredientRepository;
    }

    // 1. Create recipe
    public RecipeResponse createRecipe(RecipeRequest request) {

        Product product = productRepository.findById(
                request.getProductId()
        ).orElseThrow(() ->
                new ResourceNotFoundException(
                        "Product not found with ID: " + request.getProductId()
                ));

        if (!product.isAvailable()) {
            throw new RuntimeException(
                    "Cannot create recipe for an unavailable product"
            );
        }

        if (recipeRepository.existsByProduct_Id(product.getId())) {
            throw new RuntimeException(
                    "Recipe already exists for this product"
            );
        }

        validateIngredients(request.getIngredients());

        Recipe recipe = new Recipe();
        recipe.setProduct(product);
        recipe.setInstructions(request.getInstructions());

        Recipe savedRecipe = recipeRepository.save(recipe);

        saveRecipeIngredients(savedRecipe, request.getIngredients());

        return convertToResponse(savedRecipe);
    }

    // 2. Get all recipes
    @Transactional(readOnly = true)
    public List<RecipeResponse> getAllRecipes() {

        return recipeRepository.findAll()
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    // 3. Get recipe by ID
    @Transactional(readOnly = true)
    public RecipeResponse getRecipeById(Long id) {

        Recipe recipe = recipeRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Recipe not found with ID: " + id
                        ));

        return convertToResponse(recipe);
    }

    // 4. Get recipe by product ID
    @Transactional(readOnly = true)
    public RecipeResponse getRecipeByProductId(Long productId) {

        Recipe recipe = recipeRepository.findByProduct_Id(productId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Recipe not found for product ID: " + productId
                        ));

        return convertToResponse(recipe);
    }

    // 5. Update recipe
    public RecipeResponse updateRecipe(
            Long id, RecipeRequest request) {

        Recipe recipe = recipeRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Recipe not found with ID: " + id
                        ));

        Product product = productRepository.findById(
                request.getProductId()
        ).orElseThrow(() ->
                new ResourceNotFoundException(
                        "Product not found with ID: " + request.getProductId()
                ));

        if (!product.isAvailable()) {
            throw new RuntimeException(
                    "Cannot assign recipe to an unavailable product"
            );
        }

        if (!recipe.getProduct().getId().equals(product.getId())
                && recipeRepository.existsByProduct_Id(product.getId())) {

            throw new RuntimeException(
                    "Recipe already exists for this product"
            );
        }

        validateIngredients(request.getIngredients());

        recipe.setProduct(product);
        recipe.setInstructions(request.getInstructions());

        recipeRepository.save(recipe);

        // Delete existing recipe ingredients
        recipeIngredientRepository.deleteByRecipe_Id(id);

        // Flush deletion before inserting new ingredients
        recipeIngredientRepository.flush();

        // Save updated recipe ingredients
        saveRecipeIngredients(recipe, request.getIngredients());

        return convertToResponse(recipe);
    }

    // 6. Delete recipe
    public String deleteRecipe(Long id) {

        Recipe recipe = recipeRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Recipe not found with ID: " + id
                        ));

        recipeIngredientRepository.deleteByRecipe_Id(id);

        recipeRepository.delete(recipe);

        return "Recipe deleted successfully";
    }

    // Validate ingredient IDs, duplicate entries and active status
    private void validateIngredients(
            List<RecipeIngredientRequest> ingredients) {

        Set<Long> ingredientIds = new HashSet<>();

        for (RecipeIngredientRequest item : ingredients) {

            if (!ingredientIds.add(item.getIngredientId())) {
                throw new RuntimeException(
                        "Duplicate ingredient ID: " + item.getIngredientId()
                );
            }

            Ingredient ingredient = ingredientRepository.findById(
                    item.getIngredientId()
            ).orElseThrow(() ->
                    new ResourceNotFoundException(
                            "Ingredient not found with ID: "
                                    + item.getIngredientId()
                    ));

            if (!ingredient.isActive()) {
                throw new RuntimeException(
                        "Ingredient is inactive: "
                                + ingredient.getIngredientName()
                );
            }
        }
    }

    // Save recipe ingredients
    private void saveRecipeIngredients(
            Recipe recipe,
            List<RecipeIngredientRequest> ingredients) {

        for (RecipeIngredientRequest item : ingredients) {

            Ingredient ingredient = ingredientRepository.findById(
                    item.getIngredientId()
            ).orElseThrow(() ->
                    new ResourceNotFoundException(
                            "Ingredient not found with ID: "
                                    + item.getIngredientId()
                    ));

            RecipeIngredient recipeIngredient =
                    new RecipeIngredient();

            recipeIngredient.setRecipe(recipe);
            recipeIngredient.setIngredient(ingredient);
            recipeIngredient.setQuantity(item.getQuantity());

            recipeIngredientRepository.save(recipeIngredient);
        }
    }

    // Convert Entity to Response DTO
    private RecipeResponse convertToResponse(Recipe recipe) {

        List<RecipeResponse.RecipeIngredientResponse> ingredients =
                recipeIngredientRepository.findByRecipe_Id(recipe.getId())
                        .stream()
                        .map(item ->
                                new RecipeResponse.RecipeIngredientResponse(
                                        item.getIngredient().getId(),
                                        item.getIngredient().getIngredientName(),
                                        item.getIngredient().getUnit(),
                                        item.getQuantity()
                                )
                        )
                        .toList();

        return new RecipeResponse(
                recipe.getId(),
                recipe.getProduct().getId(),
                recipe.getProduct().getProductName(),
                recipe.getInstructions(),
                ingredients,
                recipe.getCreatedAt(),
                recipe.getUpdatedAt()
        );
    }
}
