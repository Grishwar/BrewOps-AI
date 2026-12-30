
package com.brewops.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.brewops.backend.dto.InventoryRequest;
import com.brewops.backend.dto.InventoryResponse;
import com.brewops.backend.dto.StockUpdateRequest;
import com.brewops.backend.service.InventoryService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    // 1. Add initial inventory
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public InventoryResponse createInventory(
            @Valid @RequestBody InventoryRequest request) {

        return inventoryService.createInventory(request);
    }

    // 2. Get all inventory
    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BRANCH_MANAGER', 'BUSINESS_ANALYST')")
    public List<InventoryResponse> getAllInventory() {
        return inventoryService.getAllInventory();
    }

    // 3. Get inventory by ID
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BRANCH_MANAGER', 'BUSINESS_ANALYST')")
    public InventoryResponse getInventoryById(
            @PathVariable Long id) {

        return inventoryService.getInventoryById(id);
    }

    // 4. Get inventory by branch
@GetMapping("/branch/{branchId}")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BRANCH_MANAGER', 'STAFF', 'BUSINESS_ANALYST')")
public List<InventoryResponse> getInventoryByBranch(
        @PathVariable Long branchId) {

    return inventoryService.getInventoryByBranch(branchId);
}

    // 5. Get low-stock inventory
    @GetMapping("/low-stock")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BRANCH_MANAGER', 'BUSINESS_ANALYST')")
    public List<InventoryResponse> getLowStockInventory() {
        return inventoryService.getLowStockInventory();
    }

    // 6. Stock-In
    @PostMapping("/stock-in")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BRANCH_MANAGER')")
    public InventoryResponse stockIn(
            @Valid @RequestBody StockUpdateRequest request) {

        return inventoryService.stockIn(request);
    }

    // 7. Stock-Out
    @PostMapping("/stock-out")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BRANCH_MANAGER')")
    public InventoryResponse stockOut(
            @Valid @RequestBody StockUpdateRequest request) {

        return inventoryService.stockOut(request);
    }
}
