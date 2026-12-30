
package com.brewops.backend.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.brewops.backend.dto.DailySalesResponse;
import com.brewops.backend.service.SalesHistoryService;

@RestController
@RequestMapping("/api/ai/sales-history")
public class SalesHistoryController {

    private final SalesHistoryService salesHistoryService;

    public SalesHistoryController(
            SalesHistoryService salesHistoryService) {
        this.salesHistoryService = salesHistoryService;
    }

    // Global sales history: Super Admin and Business Analyst
    @GetMapping("/global")
    public ResponseEntity<List<DailySalesResponse>> getGlobalSales(
            Authentication authentication,
            @RequestParam(defaultValue = "90")
            int days) {

        validateDays(days);

        LocalDateTime startDate =
                LocalDate.now().minusDays(days - 1L).atStartOfDay();

        return ResponseEntity.ok(
                salesHistoryService.getGlobalDailySales(
                        authentication.getName(),
                        startDate
                )
        );
    }

    // Branch sales history: assigned Branch Manager and Staff
    @GetMapping("/branch/{branchId}")
    public ResponseEntity<List<DailySalesResponse>> getBranchSales(
            Authentication authentication,
            @PathVariable Long branchId,
            @RequestParam(defaultValue = "90")
            int days) {

        validateDays(days);

        LocalDateTime startDate =
                LocalDate.now().minusDays(days - 1L).atStartOfDay();

        return ResponseEntity.ok(
                salesHistoryService.getBranchDailySales(
                        authentication.getName(),
                        branchId,
                        startDate
                )
        );
    }

    private void validateDays(int days) {
        if (days < 1 || days > 365) {
            throw new IllegalArgumentException(
                    "Days must be between 1 and 365");
        }
    }
}
