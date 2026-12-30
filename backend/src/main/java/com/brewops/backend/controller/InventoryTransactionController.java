
package com.brewops.backend.controller;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.brewops.backend.dto.InventoryTransactionResponse;
import com.brewops.backend.service.InventoryTransactionService;

@RestController
@RequestMapping("/api/inventory-transactions")
public class InventoryTransactionController {

    private final InventoryTransactionService transactionService;

    public InventoryTransactionController(
            InventoryTransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BRANCH_MANAGER', 'BUSINESS_ANALYST')")
    public List<InventoryTransactionResponse> getAllTransactions() {
        return transactionService.getAllTransactions();
    }

    @GetMapping("/branch/{branchId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BRANCH_MANAGER', 'BUSINESS_ANALYST')")
    public List<InventoryTransactionResponse> getTransactionsByBranch(
            @PathVariable Long branchId) {
        return transactionService.getTransactionsByBranch(branchId);
    }

    @GetMapping("/ingredient/{ingredientId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BRANCH_MANAGER', 'BUSINESS_ANALYST')")
    public List<InventoryTransactionResponse> getTransactionsByIngredient(
            @PathVariable Long ingredientId) {
        return transactionService.getTransactionsByIngredient(ingredientId);
    }

    @GetMapping("/branch/{branchId}/ingredient/{ingredientId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BRANCH_MANAGER', 'BUSINESS_ANALYST')")
    public List<InventoryTransactionResponse> getTransactionsByBranchAndIngredient(
            @PathVariable Long branchId,
            @PathVariable Long ingredientId) {
        return transactionService.getTransactionsByBranchAndIngredient(
                branchId, ingredientId);
    }
}
