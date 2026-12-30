
package com.brewops.backend.dto;

import java.time.LocalDateTime;

public class IngredientResponse {

    private Long id;
    private String ingredientName;
    private String ingredientCode;
    private String unit;
    private String description;
    private boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public IngredientResponse(
            Long id,
            String ingredientName,
            String ingredientCode,
            String unit,
            String description,
            boolean active,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {

        this.id = id;
        this.ingredientName = ingredientName;
        this.ingredientCode = ingredientCode;
        this.unit = unit;
        this.description = description;
        this.active = active;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() {
        return id;
    }

    public String getIngredientName() {
        return ingredientName;
    }

    public String getIngredientCode() {
        return ingredientCode;
    }

    public String getUnit() {
        return unit;
    }

    public String getDescription() {
        return description;
    }

    public boolean isActive() {
        return active;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
