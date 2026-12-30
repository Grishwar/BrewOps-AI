
package com.brewops.backend.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.brewops.backend.dto.MonthlyRevenueResponse;
import com.brewops.backend.service.MonthlyRevenueService;

@RestController
@RequestMapping("/api/dashboard")
public class MonthlyRevenueController {

    private final MonthlyRevenueService monthlyRevenueService;

    public MonthlyRevenueController(
            MonthlyRevenueService monthlyRevenueService) {

        this.monthlyRevenueService = monthlyRevenueService;
    }

    // Global monthly revenue
    @GetMapping("/monthly-revenue")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BUSINESS_ANALYST')")
    public ResponseEntity<List<MonthlyRevenueResponse>>
            getMonthlyRevenue() {

        return ResponseEntity.ok(
                monthlyRevenueService.getMonthlyRevenue()
        );
    }

    // Assigned branch monthly revenue
    @GetMapping("/monthly-revenue/branch/{branchId}")
    @PreAuthorize("hasAnyRole('BRANCH_MANAGER', 'STAFF')")
    public ResponseEntity<List<MonthlyRevenueResponse>>
            getBranchMonthlyRevenue(
                    @PathVariable Long branchId,
                    Authentication authentication) {

        return ResponseEntity.ok(
                monthlyRevenueService.getMonthlyRevenueByBranch(
                        branchId,
                        authentication.getName()
                )
        );
    }
}
