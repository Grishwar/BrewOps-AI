
package com.brewops.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.brewops.backend.entity.InventoryTransactionType;

public class InventoryTransactionResponse {

    private Long id;
    private Long branchId;
    private String branchName;
    private Long ingredientId;
    private String ingredientName;
    private InventoryTransactionType transactionType;
    private BigDecimal quantity;
    private BigDecimal previousQuantity;
    private BigDecimal newQuantity;
    private String reason;
    private LocalDateTime createdAt;

    public InventoryTransactionResponse(
            Long id,
            Long branchId,
            String branchName,
            Long ingredientId,
            String ingredientName,
            InventoryTransactionType transactionType,
            BigDecimal quantity,
            BigDecimal previousQuantity,
            BigDecimal newQuantity,
            String reason,
            LocalDateTime createdAt) {

        this.id = id;
        this.branchId = branchId;
        this.branchName = branchName;
        this.ingredientId = ingredientId;
        this.ingredientName = ingredientName;
        this.transactionType = transactionType;
        this.quantity = quantity;
        this.previousQuantity = previousQuantity;
        this.newQuantity = newQuantity;
        this.reason = reason;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public Long getBranchId() { return branchId; }
    public String getBranchName() { return branchName; }
    public Long getIngredientId() { return ingredientId; }
    public String getIngredientName() { return ingredientName; }
    public InventoryTransactionType getTransactionType() { return transactionType; }
    public BigDecimal getQuantity() { return quantity; }
    public BigDecimal getPreviousQuantity() { return previousQuantity; }
    public BigDecimal getNewQuantity() { return newQuantity; }
    public String getReason() { return reason; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
