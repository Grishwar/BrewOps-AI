package com.brewops.backend.controller;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.brewops.backend.dto.DailyProductDemandResponse;
import com.brewops.backend.dto.ProductDemandCoverageResponse;
import com.brewops.backend.service.ProductDemandHistoryService;

@RestController
@RequestMapping("/api/ai/product-demand")
public class ProductDemandHistoryController {

    private final ProductDemandHistoryService demandService;

    public ProductDemandHistoryController(
            ProductDemandHistoryService demandService) {
        this.demandService = demandService;
    }

    // Global daily product demand.
    @GetMapping("/global")
    public List<DailyProductDemandResponse> getGlobalDailyDemand(
            @RequestParam(defaultValue = "90") int historyDays,
            Authentication authentication) {

        return demandService.getGlobalDailyDemand(
                historyDays,
                authentication.getName()
        );
    }

    // Branch-specific daily product demand.
    @GetMapping("/branch/{branchId}")
    public List<DailyProductDemandResponse> getBranchDailyDemand(
            @PathVariable Long branchId,
            @RequestParam(defaultValue = "90") int historyDays,
            Authentication authentication) {

        return demandService.getBranchDailyDemand(
                branchId,
                historyDays,
                authentication.getName()
        );
    }

    // Global product demand historical coverage.
    @GetMapping("/coverage/global")
    public List<ProductDemandCoverageResponse> getGlobalDemandCoverage(
            @RequestParam(defaultValue = "90") int historyDays,
            Authentication authentication) {

        return demandService.getGlobalDemandCoverage(
                historyDays,
                authentication.getName()
        );
    }

    // Branch-specific product demand historical coverage.
    @GetMapping("/coverage/branch/{branchId}")
    public List<ProductDemandCoverageResponse> getBranchDemandCoverage(
            @PathVariable Long branchId,
            @RequestParam(defaultValue = "90") int historyDays,
            Authentication authentication) {

        return demandService.getBranchDemandCoverage(
                branchId,
                historyDays,
                authentication.getName()
        );
    }
}