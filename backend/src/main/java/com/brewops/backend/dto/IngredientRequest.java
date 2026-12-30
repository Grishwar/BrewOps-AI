
package com.brewops.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class IngredientRequest {

    @NotBlank(message = "Ingredient name is required")
    @Size(max = 100)
    private String ingredientName;

    @NotBlank(message = "Ingredient code is required")
    @Size(max = 30)
    private String ingredientCode;

    @NotBlank(message = "Unit is required")
    @Size(max = 20)
    private String unit;

    private String description;

    public String getIngredientName() {
        return ingredientName;
    }

    public void setIngredientName(String ingredientName) {
        this.ingredientName = ingredientName;
    }

    public String getIngredientCode() {
        return ingredientCode;
    }

    public void setIngredientCode(String ingredientCode) {
        this.ingredientCode = ingredientCode;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
