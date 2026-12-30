
package com.brewops.backend.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.brewops.backend.dto.DailyIngredientConsumptionResponse;
import com.brewops.backend.dto.InventoryConsumptionResponse;
import com.brewops.backend.service.InventoryConsumptionService;

@RestController
@RequestMapping("/api/dashboard")
public class InventoryConsumptionController {

    private final InventoryConsumptionService service;

    public InventoryConsumptionController(
            InventoryConsumptionService service) {
        this.service = service;
    }

    // Cumulative ingredient consumption.
    @GetMapping("/inventory-consumption")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BUSINESS_ANALYST')")
    public ResponseEntity<List<InventoryConsumptionResponse>>
            getIngredientConsumption() {

        return ResponseEntity.ok(
                service.getIngredientConsumption()
        );
    }

    // Daily ingredient consumption for AI inventory optimization.
    @GetMapping("/inventory-consumption/daily")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BUSINESS_ANALYST')")
    public ResponseEntity<List<DailyIngredientConsumptionResponse>>
            getDailyIngredientConsumption(
                    @RequestParam(defaultValue = "30")
                    int historyDays) {

        return ResponseEntity.ok(
                service.getDailyIngredientConsumption(historyDays)
        );
    }
}
