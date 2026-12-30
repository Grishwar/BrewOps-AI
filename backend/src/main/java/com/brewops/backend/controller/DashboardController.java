
package com.brewops.backend.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.brewops.backend.dto.DashboardSummaryResponse;
import com.brewops.backend.dto.RevenueDateRangeResponse;
import com.brewops.backend.service.DashboardService;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    // 1. Global dashboard summary
    // SUPER_ADMIN and BUSINESS_ANALYST

    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BUSINESS_ANALYST')")
    public ResponseEntity<DashboardSummaryResponse> getDashboardSummary() {

        DashboardSummaryResponse response =
                dashboardService.getDashboardSummary();

        return ResponseEntity.ok(response);
    }

    // 2. Branch-specific dashboard summary
    // BRANCH_MANAGER and STAFF

    @GetMapping("/branch/{branchId}/summary")
    @PreAuthorize("hasAnyRole('BRANCH_MANAGER', 'STAFF')")
    public ResponseEntity<DashboardSummaryResponse> getBranchDashboardSummary(
            @PathVariable Long branchId,
            Authentication authentication) {

        DashboardSummaryResponse response =
                dashboardService.getBranchDashboardSummary(
                        branchId,
                        authentication.getName()
                );

        return ResponseEntity.ok(response);
    }

    // 3. Global revenue between selected dates
    // SUPER_ADMIN and BUSINESS_ANALYST

    @GetMapping("/revenue")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BUSINESS_ANALYST')")
    public ResponseEntity<RevenueDateRangeResponse> getRevenueBetweenDates(

            @RequestParam
            @DateTimeFormat(iso = ISO.DATE)
            LocalDate startDate,

            @RequestParam
            @DateTimeFormat(iso = ISO.DATE)
            LocalDate endDate) {

        RevenueDateRangeResponse response =
                dashboardService.getRevenueBetweenDates(
                        startDate,
                        endDate
                );

        return ResponseEntity.ok(response);
    }
}
