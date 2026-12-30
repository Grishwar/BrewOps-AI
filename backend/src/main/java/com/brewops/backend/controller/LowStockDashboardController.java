package com.brewops.backend.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.brewops.backend.dto.LowStockDashboardResponse;
import com.brewops.backend.service.LowStockDashboardService;

@RestController
@RequestMapping("/api/dashboard")
public class LowStockDashboardController {

    private final LowStockDashboardService dashboardService;

    public LowStockDashboardController(
            LowStockDashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/low-stock")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BRANCH_MANAGER', 'BUSINESS_ANALYST')")
    public ResponseEntity<List<LowStockDashboardResponse>> getLowStockItems() {

        return ResponseEntity.ok(
                dashboardService.getLowStockItems()
        );
    }
}