
package com.brewops.backend.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.brewops.backend.dto.DailySalesAnalyticsResponse;
import com.brewops.backend.dto.HourlySalesResponse;
import com.brewops.backend.dto.ProductSalesResponse;
import com.brewops.backend.service.SalesIntelligenceService;

@RestController
@RequestMapping("/api/sales-intelligence")
public class SalesIntelligenceController {

    private final SalesIntelligenceService salesIntelligenceService;

    public SalesIntelligenceController(
            SalesIntelligenceService salesIntelligenceService) {
        this.salesIntelligenceService = salesIntelligenceService;
    }

    // GLOBAL DAILY SALES

    @GetMapping("/daily")
    public ResponseEntity<List<DailySalesAnalyticsResponse>> getGlobalDailySales(
            @RequestParam @DateTimeFormat(iso = ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = ISO.DATE) LocalDate endDate,
            Authentication authentication) {

        return ResponseEntity.ok(
                salesIntelligenceService.getGlobalDailySales(
                        startDate, endDate, authentication.getName()
                )
        );
    }

    // BRANCH DAILY SALES

    @GetMapping("/branch/{branchId}/daily")
    public ResponseEntity<List<DailySalesAnalyticsResponse>> getBranchDailySales(
            @PathVariable Long branchId,
            @RequestParam @DateTimeFormat(iso = ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = ISO.DATE) LocalDate endDate,
            Authentication authentication) {

        return ResponseEntity.ok(
                salesIntelligenceService.getBranchDailySales(
                        branchId, startDate, endDate, authentication.getName()
                )
        );
    }

    // GLOBAL PRODUCT SALES

    @GetMapping("/products")
    public ResponseEntity<List<ProductSalesResponse>> getGlobalProductSales(
            @RequestParam @DateTimeFormat(iso = ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = ISO.DATE) LocalDate endDate,
            Authentication authentication) {

        return ResponseEntity.ok(
                salesIntelligenceService.getGlobalProductSales(
                        startDate, endDate, authentication.getName()
                )
        );
    }

    // BRANCH PRODUCT SALES

    @GetMapping("/branch/{branchId}/products")
    public ResponseEntity<List<ProductSalesResponse>> getBranchProductSales(
            @PathVariable Long branchId,
            @RequestParam @DateTimeFormat(iso = ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = ISO.DATE) LocalDate endDate,
            Authentication authentication) {

        return ResponseEntity.ok(
                salesIntelligenceService.getBranchProductSales(
                        branchId, startDate, endDate, authentication.getName()
                )
        );
    }

    // GLOBAL HOURLY SALES

    @GetMapping("/hourly")
    public ResponseEntity<List<HourlySalesResponse>> getGlobalHourlySales(
            @RequestParam @DateTimeFormat(iso = ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = ISO.DATE) LocalDate endDate,
            Authentication authentication) {

        return ResponseEntity.ok(
                salesIntelligenceService.getGlobalHourlySales(
                        startDate, endDate, authentication.getName()
                )
        );
    }

    // BRANCH HOURLY SALES

    @GetMapping("/branch/{branchId}/hourly")
    public ResponseEntity<List<HourlySalesResponse>> getBranchHourlySales(
            @PathVariable Long branchId,
            @RequestParam @DateTimeFormat(iso = ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = ISO.DATE) LocalDate endDate,
            Authentication authentication) {

        return ResponseEntity.ok(
                salesIntelligenceService.getBranchHourlySales(
                        branchId, startDate, endDate, authentication.getName()
                )
        );
    }
}
