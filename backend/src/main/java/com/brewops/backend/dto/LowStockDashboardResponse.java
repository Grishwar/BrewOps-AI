package com.brewops.backend.dto;

import java.math.BigDecimal;

public class LowStockDashboardResponse {

    private Long inventoryId;
    private Long branchId;
    private String branchName;
    private Long ingredientId;
    private String ingredientName;
    private String unit;
    private BigDecimal availableQuantity;
    private BigDecimal minimumStockLevel;
    private boolean lowStock;

    public LowStockDashboardResponse(
            Long inventoryId,
            Long branchId,
            String branchName,
            Long ingredientId,
            String ingredientName,
            String unit,
            BigDecimal availableQuantity,
            BigDecimal minimumStockLevel,
            boolean lowStock) {

        this.inventoryId = inventoryId;
        this.branchId = branchId;
        this.branchName = branchName;
        this.ingredientId = ingredientId;
        this.ingredientName = ingredientName;
        this.unit = unit;
        this.availableQuantity = availableQuantity;
        this.minimumStockLevel = minimumStockLevel;
        this.lowStock = lowStock;
    }

    public Long getInventoryId() {
        return inventoryId;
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

    public BigDecimal getAvailableQuantity() {
        return availableQuantity;
    }

    public BigDecimal getMinimumStockLevel() {
        return minimumStockLevel;
    }

    public boolean isLowStock() {
        return lowStock;
    }
}