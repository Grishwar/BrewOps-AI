package com.brewops.backend.dto;

import java.math.BigDecimal;

public class InventoryConsumptionResponse {

    private Long branchId;
    private String branchName;
    private Long ingredientId;
    private String ingredientName;
    private String unit;
    private BigDecimal totalQuantityConsumed;

    public InventoryConsumptionResponse(
            Long branchId,
            String branchName,
            Long ingredientId,
            String ingredientName,
            String unit,
            BigDecimal totalQuantityConsumed) {

        this.branchId = branchId;
        this.branchName = branchName;
        this.ingredientId = ingredientId;
        this.ingredientName = ingredientName;
        this.unit = unit;
        this.totalQuantityConsumed = totalQuantityConsumed;
    }

    public Long getBranchId() {
        return branchId;
    }

    public String getBranchName() {
        return branchName;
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

    public BigDecimal getTotalQuantityConsumed() {
        return totalQuantityConsumed;
    }
}