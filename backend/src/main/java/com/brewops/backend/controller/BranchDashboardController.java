
package com.brewops.backend.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.brewops.backend.dto.BranchDashboardResponse;
import com.brewops.backend.service.BranchDashboardService;

@RestController
@RequestMapping("/api/dashboard")
public class BranchDashboardController {

    private final BranchDashboardService branchDashboardService;

    public BranchDashboardController(
            BranchDashboardService branchDashboardService) {
        this.branchDashboardService = branchDashboardService;
    }

    @GetMapping("/branches")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BUSINESS_ANALYST')")
    public ResponseEntity<List<BranchDashboardResponse>>
            getBranchPerformance() {

        List<BranchDashboardResponse> response =
                branchDashboardService.getBranchPerformance();

        return ResponseEntity.ok(response);
    }
}
