package com.brewops.backend.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.brewops.backend.dto.OrderStatusDashboardResponse;
import com.brewops.backend.service.OrderStatusDashboardService;

@RestController
@RequestMapping("/api/dashboard")
public class OrderStatusDashboardController {

    private final OrderStatusDashboardService dashboardService;

    public OrderStatusDashboardController(
            OrderStatusDashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/order-status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BUSINESS_ANALYST')")
    public ResponseEntity<List<OrderStatusDashboardResponse>>
            getOrderStatusSummary() {

        return ResponseEntity.ok(
                dashboardService.getOrderStatusSummary()
        );
    }
}