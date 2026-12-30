
package com.brewops.backend.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.brewops.backend.entity.Ingredient;
import com.brewops.backend.entity.Inventory;
import com.brewops.backend.entity.Recipe;
import com.brewops.backend.entity.RecipeIngredient;
import com.brewops.backend.repository.InventoryRepository;
import com.brewops.backend.repository.RecipeIngredientRepository;
import com.brewops.backend.repository.RecipeRepository;

@Service
@Transactional(readOnly = true)
public class ProductIngredientDemandService {

    private final ProductDemandForecastService forecastService;
    private final RecipeRepository recipeRepository;
    private final RecipeIngredientRepository recipeIngredientRepository;
    private final InventoryRepository inventoryRepository;

    public ProductIngredientDemandService(
            ProductDemandForecastService forecastService,
            RecipeRepository recipeRepository,
            RecipeIngredientRepository recipeIngredientRepository,
            InventoryRepository inventoryRepository) {

        this.forecastService = forecastService;
        this.recipeRepository = recipeRepository;
        this.recipeIngredientRepository = recipeIngredientRepository;
        this.inventoryRepository = inventoryRepository;
    }

    public Map<String, Object> getGlobalIngredientDemand(
            String email,
            int historyDays,
            int forecastDays) {

        Map<String, Object> forecast =
                forecastService.forecastGlobalProductDemand(
                        email,
                        historyDays,
                        forecastDays
                );

        return calculateIngredientDemand(forecast);
    }

    public Map<String, Object> getBranchIngredientDemand(
            String email,
            Long branchId,
            int historyDays,
            int forecastDays) {

        if (branchId == null || branchId <= 0) {
            throw new IllegalArgumentException(
                    "A valid branch ID is required"
            );
        }

        Map<String, Object> forecast =
                forecastService.forecastBranchProductDemand(
                        email,
                        branchId,
                        historyDays,
                        forecastDays
                );

        return calculateIngredientDemand(forecast);
    }

    private Map<String, Object> calculateIngredientDemand(
            Map<String, Object> forecast) {

        Map<String, Object> response = new LinkedHashMap<>();

        List<Map<String, Object>> results =
                getResultList(forecast.get("results"));

        Map<String, Map<String, Object>> aggregatedIngredients =
                new LinkedHashMap<>();

        List<Map<String, Object>> missingRecipes =
                new ArrayList<>();

        int forecastedProducts = 0;
        int productsWithoutRecipes = 0;

        for (Map<String, Object> productResult : results) {

            Object predictedTotal =
                    productResult.get("predicted_total_demand");

            if (predictedTotal == null) {
                continue;
            }

            BigDecimal predictedQuantity =
                    toBigDecimal(predictedTotal);

            if (predictedQuantity.signum() <= 0) {
                continue;
            }

            forecastedProducts++;

            Long productId =
                    toLong(productResult.get("product_id"));

            Long branchId =
                    toLong(productResult.get("branch_id"));

            String productName =
                    String.valueOf(productResult.get("product_name"));

            String branchName =
                    String.valueOf(productResult.get("branch_name"));

            Recipe recipe = recipeRepository
                    .findByProduct_Id(productId)
                    .orElse(null);

            if (recipe == null) {

                productsWithoutRecipes++;

                Map<String, Object> missing =
                        new LinkedHashMap<>();

                missing.put("branch_id", branchId);
                missing.put("branch_name", branchName);
                missing.put("product_id", productId);
                missing.put("product_name", productName);
                missing.put("status", "MISSING_RECIPE");

                missingRecipes.add(missing);

                continue;
            }

            List<RecipeIngredient> recipeIngredients =
                    recipeIngredientRepository.findByRecipe_Id(
                            recipe.getId()
                    );

            for (RecipeIngredient recipeIngredient : recipeIngredients) {

                Ingredient ingredient =
                        recipeIngredient.getIngredient();

                if (ingredient == null || !ingredient.isActive()) {
                    continue;
                }

                BigDecimal requiredQuantity =
                        predictedQuantity.multiply(
                                recipeIngredient.getQuantity()
                        );

                String aggregationKey =
                        branchId + ":" + ingredient.getId();

                Map<String, Object> aggregate =
                        aggregatedIngredients.get(aggregationKey);

                if (aggregate == null) {

                    aggregate = new LinkedHashMap<>();

                    aggregate.put("branch_id", branchId);
                    aggregate.put("branch_name", branchName);
                    aggregate.put("ingredient_id", ingredient.getId());
                    aggregate.put(
                            "ingredient_name",
                            ingredient.getIngredientName()
                    );
                    aggregate.put(
                            "ingredient_code",
                            ingredient.getIngredientCode()
                    );
                    aggregate.put("unit", ingredient.getUnit());
                    aggregate.put(
                            "required_quantity",
                            BigDecimal.ZERO
                    );

                    aggregatedIngredients.put(
                            aggregationKey,
                            aggregate
                    );
                }

                BigDecimal currentRequired =
                        (BigDecimal) aggregate.get("required_quantity");

                aggregate.put(
                        "required_quantity",
                        currentRequired.add(requiredQuantity)
                );
            }
        }

        List<Map<String, Object>> ingredientRequirements =
                new ArrayList<>();

        int shortageCount = 0;
        int lowStockCount = 0;

        for (Map<String, Object> aggregate :
                aggregatedIngredients.values()) {

            Long branchId =
                    toLong(aggregate.get("branch_id"));

            Long ingredientId =
                    toLong(aggregate.get("ingredient_id"));

            BigDecimal requiredQuantity =
                    (BigDecimal) aggregate.get("required_quantity");

            Inventory inventory = inventoryRepository
                    .findByBranch_IdAndIngredient_Id(
                            branchId,
                            ingredientId
                    )
                    .orElse(null);

            BigDecimal availableQuantity =
                    inventory == null
                            ? BigDecimal.ZERO
                            : inventory.getAvailableQuantity();

            BigDecimal minimumStockLevel =
                    inventory == null
                            ? BigDecimal.ZERO
                            : inventory.getMinimumStockLevel();

            BigDecimal projectedRemaining =
                    availableQuantity.subtract(requiredQuantity);

            BigDecimal shortageQuantity =
                    requiredQuantity.subtract(availableQuantity)
                            .max(BigDecimal.ZERO);

            String status;

            if (inventory == null) {
                status = "INVENTORY_RECORD_MISSING";
            } else if (shortageQuantity.signum() > 0) {
                status = "SHORTAGE";
                shortageCount++;
            } else if (projectedRemaining.compareTo(
                    minimumStockLevel) <= 0) {
                status = "LOW_STOCK";
                lowStockCount++;
            } else {
                status = "SUFFICIENT_STOCK";
            }

            Map<String, Object> item =
                    new LinkedHashMap<>(aggregate);

            item.put(
                    "required_quantity",
                    round(requiredQuantity)
            );

            item.put(
                    "available_quantity",
                    round(availableQuantity)
            );

            item.put(
                    "minimum_stock_level",
                    round(minimumStockLevel)
            );

            item.put(
                    "projected_remaining_quantity",
                    round(projectedRemaining)
            );

            item.put(
                    "shortage_quantity",
                    round(shortageQuantity)
            );

            item.put("inventory_record_exists", inventory != null);
            item.put("status", status);

            ingredientRequirements.add(item);
        }

        boolean insufficientForecastData =
                forecastedProducts == 0;

        response.put(
                "model_name",
                forecast.get("model_name")
        );

        response.put(
                "history_days",
                forecast.get("history_days")
        );

        response.put(
                "forecast_days",
                forecast.get("forecast_days")
        );

        response.put(
                "total_products",
                forecast.get("total_products")
        );

        response.put(
                "forecasted_products",
                forecastedProducts
        );

        response.put(
                "products_without_recipes",
                productsWithoutRecipes
        );

        response.put(
                "insufficient_data",
                insufficientForecastData
        );

        response.put(
                "ingredient_requirements",
                ingredientRequirements
        );

        response.put(
                "missing_recipes",
                missingRecipes
        );

        response.put(
                "total_ingredients",
                ingredientRequirements.size()
        );

        response.put(
                "shortage_count",
                shortageCount
        );

        response.put(
                "low_stock_count",
                lowStockCount
        );

        response.put(
                "status",
                insufficientForecastData
                        ? "INSUFFICIENT_PRODUCT_DEMAND_DATA"
                        : "CALCULATED"
        );

        response.put(
                "message",
                insufficientForecastData
                        ? "Ingredient demand cannot be calculated because product demand forecasts are unavailable."
                        : "Ingredient requirements calculated using product forecasts and active recipes."
        );

        return response;
    }

    private List<Map<String, Object>> getResultList(Object value) {

        List<Map<String, Object>> results = new ArrayList<>();

        if (!(value instanceof List<?> list)) {
            return results;
        }

        for (Object item : list) {

            if (item instanceof Map<?, ?> map) {

                Map<String, Object> result =
                        new LinkedHashMap<>();

                for (Map.Entry<?, ?> entry : map.entrySet()) {

                    result.put(
                            String.valueOf(entry.getKey()),
                            entry.getValue()
                    );
                }

                results.add(result);
            }
        }

        return results;
    }

    private BigDecimal toBigDecimal(Object value) {

        if (value instanceof BigDecimal decimal) {
            return decimal;
        }

        if (value instanceof Number number) {
            return BigDecimal.valueOf(number.doubleValue());
        }

        throw new IllegalArgumentException(
                "Invalid numeric value in product demand forecast"
        );
    }

    private Long toLong(Object value) {

        if (value instanceof Number number) {
            return number.longValue();
        }

        throw new IllegalArgumentException(
                "Invalid ID value in product demand forecast"
        );
    }

    private BigDecimal round(BigDecimal value) {

        return value.setScale(3, RoundingMode.HALF_UP);
    }
}
