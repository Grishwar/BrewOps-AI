
package com.brewops.backend.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.brewops.backend.service.SalesForecastService;

@RestController
@RequestMapping("/api/ai/forecast")
public class SalesForecastController {

    private final SalesForecastService salesForecastService;

    public SalesForecastController(
            SalesForecastService salesForecastService) {
        this.salesForecastService = salesForecastService;
    }

    @GetMapping("/global")
    public ResponseEntity<Map<String, Object>> forecastGlobalSales(
            Authentication authentication,
            @RequestParam(defaultValue = "30") int historyDays,
            @RequestParam(defaultValue = "7") int forecastDays) {

        return ResponseEntity.ok(
                salesForecastService.forecastGlobalSales(
                        authentication.getName(),
                        historyDays,
                        forecastDays
                )
        );
    }

    @GetMapping("/branch/{branchId}")
    public ResponseEntity<Map<String, Object>> forecastBranchSales(
            Authentication authentication,
            @PathVariable Long branchId,
            @RequestParam(defaultValue = "30") int historyDays,
            @RequestParam(defaultValue = "7") int forecastDays) {

        return ResponseEntity.ok(
                salesForecastService.forecastBranchSales(
                        authentication.getName(),
                        branchId,
                        historyDays,
                        forecastDays
                )
        );
    }
}
