
package com.brewops.backend.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import org.mockito.MockitoAnnotations;

import com.brewops.backend.entity.Ingredient;
import com.brewops.backend.entity.Inventory;
import com.brewops.backend.entity.Recipe;
import com.brewops.backend.entity.RecipeIngredient;
import com.brewops.backend.repository.InventoryRepository;
import com.brewops.backend.repository.RecipeIngredientRepository;
import com.brewops.backend.repository.RecipeRepository;

class ProductIngredientDemandServiceTest {

    @Mock
    private ProductDemandForecastService forecastService;

    @Mock
    private RecipeRepository recipeRepository;

    @Mock
    private RecipeIngredientRepository recipeIngredientRepository;

    @Mock
    private InventoryRepository inventoryRepository;

    @InjectMocks
    private ProductIngredientDemandService ingredientDemandService;

    private AutoCloseable mocks;

    @BeforeEach
    void setUp() {
        mocks = MockitoAnnotations.openMocks(this);
    }

    @AfterEach
    void tearDown() throws Exception {
        mocks.close();
    }

    @Test
    void shouldCalculateIngredientRequirementsAndInventoryStatus() {

        Map<String, Object> forecast = createForecast(
                1L,
                "BrewOps Chennai T Nagar",
                1L,
                "Cappuccino",
                45.94
        );

        when(forecastService.forecastGlobalProductDemand(
                "admin@brewops.com", 90, 7))
                .thenReturn(forecast);

        Recipe recipe = mock(Recipe.class);
        when(recipe.getId()).thenReturn(1L);

        when(recipeRepository.findByProduct_Id(1L))
                .thenReturn(Optional.of(recipe));

        Ingredient coffee = createIngredient(
                1L, "Coffee Beans", "ING001", "GRAM");

        Ingredient milk = createIngredient(
                2L, "Milk", "ING002", "ML");

        Ingredient water = createIngredient(
                3L, "Water", "ING003", "ML");

        List<RecipeIngredient> recipeIngredients = List.of(
                createRecipeIngredient(coffee, "20.000"),
                createRecipeIngredient(milk, "160.000"),
                createRecipeIngredient(water, "25.000")
        );

        when(recipeIngredientRepository.findByRecipe_Id(1L))
                .thenReturn(recipeIngredients);

        Inventory coffeeInventory =
                createInventory("5541.000", "1000.000");

        Inventory milkInventory =
                createInventory("7660.000", "2000.000");

        Inventory waterInventory =
                createInventory("14285.000", "3000.000");

        when(inventoryRepository.findByBranch_IdAndIngredient_Id(1L, 1L))
                .thenReturn(Optional.of(coffeeInventory));

        when(inventoryRepository.findByBranch_IdAndIngredient_Id(1L, 2L))
                .thenReturn(Optional.of(milkInventory));

        when(inventoryRepository.findByBranch_IdAndIngredient_Id(1L, 3L))
                .thenReturn(Optional.of(waterInventory));

        Map<String, Object> result =
                ingredientDemandService.getGlobalIngredientDemand(
                        "admin@brewops.com",
                        90,
                        7
                );

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> requirements =
                (List<Map<String, Object>>) result.get(
                        "ingredient_requirements");

        assertEquals(3, requirements.size());

        Map<String, Map<String, Object>> byIngredient =
                new LinkedHashMap<>();

        for (Map<String, Object> item : requirements) {
            byIngredient.put(
                    (String) item.get("ingredient_name"),
                    item
            );
        }

        assertEquals(
                new BigDecimal("918.800"),
                byIngredient.get("Coffee Beans").get("required_quantity")
        );

        assertEquals(
                new BigDecimal("7350.400"),
                byIngredient.get("Milk").get("required_quantity")
        );

        assertEquals(
                new BigDecimal("1148.500"),
                byIngredient.get("Water").get("required_quantity")
        );

        assertEquals(
                "SUFFICIENT_STOCK",
                byIngredient.get("Coffee Beans").get("status")
        );

        assertEquals(
                "LOW_STOCK",
                byIngredient.get("Milk").get("status")
        );

        assertEquals(
                "SUFFICIENT_STOCK",
                byIngredient.get("Water").get("status")
        );

        assertEquals(0, result.get("shortage_count"));
        assertEquals(1, result.get("low_stock_count"));
        assertEquals("CALCULATED", result.get("status"));
    }

    @Test
    void shouldReturnInsufficientDataWhenForecastIsUnavailable() {

        Map<String, Object> forecast = new LinkedHashMap<>();

        forecast.put(
                "model_name",
                "Recorded Product Demand Weekday Baseline"
        );
        forecast.put("history_days", 90);
        forecast.put("forecast_days", 7);
        forecast.put("total_products", 1);
        forecast.put("results", new ArrayList<>());

        when(forecastService.forecastGlobalProductDemand(
                "admin@brewops.com", 90, 7))
                .thenReturn(forecast);

        Map<String, Object> result =
                ingredientDemandService.getGlobalIngredientDemand(
                        "admin@brewops.com",
                        90,
                        7
                );

        assertTrue((Boolean) result.get("insufficient_data"));

        assertEquals(
                "INSUFFICIENT_PRODUCT_DEMAND_DATA",
                result.get("status")
        );

        assertEquals(0, result.get("total_ingredients"));

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> requirements =
                (List<Map<String, Object>>) result.get(
                        "ingredient_requirements");

        assertTrue(requirements.isEmpty());
    }

    private Map<String, Object> createForecast(
            Long branchId,
            String branchName,
            Long productId,
            String productName,
            double predictedTotal) {

        Map<String, Object> productResult = new LinkedHashMap<>();

        productResult.put("branch_id", branchId);
        productResult.put("branch_name", branchName);
        productResult.put("product_id", productId);
        productResult.put("product_name", productName);
        productResult.put("predicted_total_demand", predictedTotal);

        Map<String, Object> forecast = new LinkedHashMap<>();

        forecast.put(
                "model_name",
                "Recorded Product Demand Weekday Baseline"
        );
        forecast.put("history_days", 90);
        forecast.put("forecast_days", 7);
        forecast.put("total_products", 1);
        forecast.put("forecasted_products", 1);
        forecast.put("results", List.of(productResult));

        return forecast;
    }

    private Ingredient createIngredient(
            Long id,
            String name,
            String code,
            String unit) {

        Ingredient ingredient = mock(Ingredient.class);

        when(ingredient.getId()).thenReturn(id);
        when(ingredient.getIngredientName()).thenReturn(name);
        when(ingredient.getIngredientCode()).thenReturn(code);
        when(ingredient.getUnit()).thenReturn(unit);
        when(ingredient.isActive()).thenReturn(true);

        return ingredient;
    }

    private RecipeIngredient createRecipeIngredient(
            Ingredient ingredient,
            String quantity) {

        RecipeIngredient recipeIngredient =
                mock(RecipeIngredient.class);

        when(recipeIngredient.getIngredient()).thenReturn(ingredient);

        when(recipeIngredient.getQuantity())
                .thenReturn(new BigDecimal(quantity));

        return recipeIngredient;
    }

    private Inventory createInventory(
            String available,
            String minimum) {

        Inventory inventory = new Inventory();

        inventory.setAvailableQuantity(new BigDecimal(available));
        inventory.setMinimumStockLevel(new BigDecimal(minimum));

        return inventory;
    }
}
