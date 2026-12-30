
package com.brewops.backend.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.brewops.backend.service.InventoryOptimizationService;

@RestController
@RequestMapping("/api/dashboard")
public class InventoryOptimizationController {

    private final InventoryOptimizationService optimizationService;

    public InventoryOptimizationController(
            InventoryOptimizationService optimizationService) {

        this.optimizationService = optimizationService;
    }

    @GetMapping("/inventory-optimization")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BUSINESS_ANALYST')")
    public ResponseEntity<Map<String, Object>> optimizeInventory(

            @RequestParam(defaultValue = "30")
            int historyDays,

            @RequestParam(defaultValue = "7")
            int forecastDays) {

        return ResponseEntity.ok(
                optimizationService.optimizeInventory(
                        historyDays,
                        forecastDays
                )
        );
    }
}
