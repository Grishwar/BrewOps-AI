
package com.brewops.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class InventoryResponse {

    private Long id;
    private Long branchId;
    private String branchName;
    private Long ingredientId;
    private String ingredientName;
    private String unit;
    private BigDecimal availableQuantity;
    private BigDecimal minimumStockLevel;
    private boolean lowStock;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public InventoryResponse(
            Long id,
            Long branchId,
            String branchName,
            Long ingredientId,
            String ingredientName,
            String unit,
            BigDecimal availableQuantity,
            BigDecimal minimumStockLevel,
            boolean lowStock,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {

        this.id = id;
        this.branchId = branchId;
        this.branchName = branchName;
        this.ingredientId = ingredientId;
        this.ingredientName = ingredientName;
        this.unit = unit;
        this.availableQuantity = availableQuantity;
        this.minimumStockLevel = minimumStockLevel;
        this.lowStock = lowStock;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() {
        return id;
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

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
