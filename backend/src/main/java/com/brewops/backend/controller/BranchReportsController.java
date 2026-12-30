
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

import com.brewops.backend.dto.RevenueDateRangeResponse;
import com.brewops.backend.service.BranchReportsService;

@RestController
@RequestMapping("/api/branch-reports")
public class BranchReportsController {

    private final BranchReportsService branchReportsService;

    public BranchReportsController(
            BranchReportsService branchReportsService) {

        this.branchReportsService = branchReportsService;
    }

    // Generate revenue report for an assigned branch.
    @GetMapping("/{branchId}/revenue")
    @PreAuthorize("hasRole('BRANCH_MANAGER')")
    public ResponseEntity<RevenueDateRangeResponse>
            getBranchRevenueReport(

                    @PathVariable Long branchId,

                    @RequestParam
                    @DateTimeFormat(iso = ISO.DATE)
                    LocalDate startDate,

                    @RequestParam
                    @DateTimeFormat(iso = ISO.DATE)
                    LocalDate endDate,

                    Authentication authentication) {

        RevenueDateRangeResponse response =
                branchReportsService.getBranchRevenueReport(
                        branchId,
                        authentication.getName(),
                        startDate,
                        endDate
                );

        return ResponseEntity.ok(response);
    }
}
