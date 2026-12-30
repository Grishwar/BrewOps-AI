
package com.brewops.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public class DailyIngredientConsumptionResponse {

    private Long branchId;
    private String branchName;
    private Long ingredientId;
    private String ingredientName;
    private String unit;
    private LocalDate consumptionDate;
    private BigDecimal quantityConsumed;

    public DailyIngredientConsumptionResponse(
            Long branchId,
            String branchName,
            Long ingredientId,
            String ingredientName,
            String unit,
            LocalDate consumptionDate,
            BigDecimal quantityConsumed) {

        this.branchId = branchId;
        this.branchName = branchName;
        this.ingredientId = ingredientId;
        this.ingredientName = ingredientName;
        this.unit = unit;
        this.consumptionDate = consumptionDate;
        this.quantityConsumed = quantityConsumed;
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

    public LocalDate getConsumptionDate() {
        return consumptionDate;
    }

    public BigDecimal getQuantityConsumed() {
        return quantityConsumed;
    }
}
