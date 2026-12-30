
package com.brewops.backend.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.brewops.backend.entity.Ingredient;
import com.brewops.backend.entity.Product;
import com.brewops.backend.entity.Recipe;
import com.brewops.backend.entity.RecipeIngredient;
import com.brewops.backend.repository.IngredientRepository;
import com.brewops.backend.repository.ProductRepository;
import com.brewops.backend.repository.RecipeIngredientRepository;
import com.brewops.backend.repository.RecipeRepository;

@Service
public class RecipeCatalogBootstrapService {

    private final IngredientRepository ingredientRepository;
    private final ProductRepository productRepository;
    private final RecipeRepository recipeRepository;
    private final RecipeIngredientRepository recipeIngredientRepository;

    public RecipeCatalogBootstrapService(
            IngredientRepository ingredientRepository,
            ProductRepository productRepository,
            RecipeRepository recipeRepository,
            RecipeIngredientRepository recipeIngredientRepository) {

        this.ingredientRepository = ingredientRepository;
        this.productRepository = productRepository;
        this.recipeRepository = recipeRepository;
        this.recipeIngredientRepository = recipeIngredientRepository;
    }

    // INITIALIZE INGREDIENTS
    @Transactional
    public void initializeIngredients() {

        createIngredient(
                "Ice", "ING011", "GRAM",
                "Ice used in chilled coffee beverages"
        );

        createIngredient(
                "Sugar Syrup", "ING012", "ML",
                "Liquid sweetener for coffee beverages"
        );

        createIngredient(
                "Chocolate Syrup", "ING013", "ML",
                "Chocolate syrup for mocha beverages"
        );

        createIngredient(
                "Chocolate", "ING014", "GRAM",
                "Chocolate used in bakery products"
        );

        createIngredient(
                "Tomato", "ING015", "GRAM",
                "Fresh tomato for sandwiches"
        );

        createIngredient(
                "Cucumber", "ING016", "GRAM",
                "Fresh cucumber for sandwiches"
        );

        createIngredient(
                "Lettuce", "ING017", "GRAM",
                "Fresh lettuce for sandwiches"
        );

        createIngredient(
                "Cheese", "ING018", "GRAM",
                "Cheese used in sandwiches"
        );

        createIngredient(
                "Caramel Syrup", "ING019", "ML",
                "Caramel syrup for frappe beverages"
        );

        createIngredient(
                "Blueberries", "ING020", "GRAM",
                "Blueberries used in muffins"
        );

        createIngredient(
                "Baking Powder", "ING021", "GRAM",
                "Leavening agent for bakery products"
        );

        createIngredient(
                "Vanilla Extract", "ING022", "ML",
                "Vanilla flavouring for bakery products"
        );

        // Activate the existing Sugar ingredient.
        activateSugar();
    }

    // CREATE INGREDIENT IF IT DOES NOT EXIST
    private void createIngredient(
            String name,
            String code,
            String unit,
            String description) {

        if (ingredientRepository
                .findByIngredientCode(code)
                .isPresent()) {
            return;
        }

        Ingredient ingredient = new Ingredient();

        ingredient.setIngredientName(name);
        ingredient.setIngredientCode(code);
        ingredient.setUnit(unit);
        ingredient.setDescription(description);
        ingredient.setActive(true);

        ingredientRepository.save(ingredient);

        System.out.println(
                "Created BrewOps ingredient: "
                + code + " - " + name
        );
    }

    // ACTIVATE EXISTING SUGAR
    private void activateSugar() {

        Ingredient sugar = ingredientRepository
                .findByIngredientCode("ING004")
                .orElse(null);

        if (sugar == null) {
            System.out.println(
                    "Sugar ING004 not found. Activation skipped."
            );
            return;
        }

        if (!sugar.isActive()) {

            sugar.setActive(true);

            ingredientRepository.save(sugar);

            System.out.println(
                    "Activated existing ingredient: ING004 - Sugar"
            );

        } else {

            System.out.println(
                    "ING004 Sugar is already active."
            );
        }
    }

    // INITIALIZE RECIPE CATALOGUE
    @Transactional
    public void initializeRecipes() {

        for (RecipeCatalogDefinitions.RecipeDefinition definition
                : RecipeCatalogDefinitions.RECIPES) {

            Product product = productRepository
                    .findByProductCode(definition.productCode())
                    .orElse(null);

            if (product == null) {

                System.out.println(
                        "Recipe skipped: Product not found - "
                        + definition.productCode()
                );

                continue;
            }

            if (!product.isAvailable()) {

                System.out.println(
                        "Recipe skipped: Product unavailable - "
                        + definition.productCode()
                );

                continue;
            }

            if (recipeRepository.existsByProduct_Id(product.getId())) {

                System.out.println(
                        "Recipe already exists: "
                        + definition.productCode()
                );

                continue;
            }

            List<Ingredient> ingredients = new ArrayList<>();

            boolean valid = true;

            // Validate all ingredients before creating recipe.
            for (RecipeCatalogDefinitions.IngredientQuantity item
                    : definition.ingredients()) {

                Ingredient ingredient = ingredientRepository
                        .findByIngredientCode(item.ingredientCode())
                        .orElse(null);

                if (ingredient == null || !ingredient.isActive()) {

                    System.out.println(
                            "Recipe skipped: Missing or inactive ingredient "
                            + item.ingredientCode()
                            + " for product "
                            + definition.productCode()
                    );

                    valid = false;
                    break;
                }

                ingredients.add(ingredient);
            }

            if (!valid) {
                continue;
            }

            // Create recipe.
            Recipe recipe = new Recipe();

            recipe.setProduct(product);
            recipe.setInstructions(definition.instructions());

            Recipe savedRecipe = recipeRepository.save(recipe);

            // Create recipe ingredient records.
            List<RecipeIngredient> recipeIngredients =
                    new ArrayList<>();

            for (int i = 0;
                    i < definition.ingredients().size();
                    i++) {

                RecipeCatalogDefinitions.IngredientQuantity item =
                        definition.ingredients().get(i);

                RecipeIngredient recipeIngredient =
                        new RecipeIngredient();

                recipeIngredient.setRecipe(savedRecipe);
                recipeIngredient.setIngredient(ingredients.get(i));
                recipeIngredient.setQuantity(item.quantity());

                recipeIngredients.add(recipeIngredient);
            }

            recipeIngredientRepository.saveAll(recipeIngredients);

            System.out.println(
                    "Created recipe: " + definition.productCode()
            );
        }

        // Add Vanilla Extract to existing Vanilla Latte if missing.
        addVanillaToExistingVanillaLatte();
    }

    // ADD VANILLA EXTRACT TO EXISTING VANILLA LATTE
    private void addVanillaToExistingVanillaLatte() {

        Product product = productRepository
                .findByProductCode("COF006")
                .orElse(null);

        if (product == null) {
            return;
        }

        Recipe recipe = recipeRepository
                .findByProduct_Id(product.getId())
                .orElse(null);

        if (recipe == null) {
            return;
        }

        Ingredient vanilla = ingredientRepository
                .findByIngredientCode("ING022")
                .orElse(null);

        if (vanilla == null || !vanilla.isActive()) {

            System.out.println(
                    "Vanilla Latte correction skipped: "
                    + "Vanilla Extract is unavailable."
            );

            return;
        }

        boolean alreadyAdded =
                recipeIngredientRepository
                        .existsByRecipe_IdAndIngredient_Id(
                                recipe.getId(),
                                vanilla.getId()
                        );

        if (alreadyAdded) {
            return;
        }

        RecipeIngredient recipeIngredient =
                new RecipeIngredient();

        recipeIngredient.setRecipe(recipe);
        recipeIngredient.setIngredient(vanilla);
        recipeIngredient.setQuantity(
                new BigDecimal("15")
        );

        recipeIngredientRepository.save(recipeIngredient);

        System.out.println(
                "Added Vanilla Extract to existing Vanilla Latte recipe."
        );
    }
}
