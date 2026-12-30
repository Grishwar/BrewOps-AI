
package com.brewops.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class RecipeResponse {

    private Long id;
    private Long productId;
    private String productName;
    private String instructions;
    private List<RecipeIngredientResponse> ingredients;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public RecipeResponse(
            Long id,
            Long productId,
            String productName,
            String instructions,
            List<RecipeIngredientResponse> ingredients,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {

        this.id = id;
        this.productId = productId;
        this.productName = productName;
        this.instructions = instructions;
        this.ingredients = ingredients;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() {
        return id;
    }

    public Long getProductId() {
        return productId;
    }

    public String getProductName() {
        return productName;
    }

    public String getInstructions() {
        return instructions;
    }

    public List<RecipeIngredientResponse> getIngredients() {
        return ingredients;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public static class RecipeIngredientResponse {

        private Long ingredientId;
        private String ingredientName;
        private String unit;
        private BigDecimal quantity;

        public RecipeIngredientResponse(
                Long ingredientId,
                String ingredientName,
                String unit,
                BigDecimal quantity) {

            this.ingredientId = ingredientId;
            this.ingredientName = ingredientName;
            this.unit = unit;
            this.quantity = quantity;
        }

        public Long getIngredientId() {
            return ingredientId;
        }

        public String getIngredientName() {
            return ingredientName;
        }

        public String getUnit() {
            return unit;
        }

        public BigDecimal getQuantity() {
            return quantity;
        }
    }
}
