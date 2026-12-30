
package com.brewops.backend.controller;

import java.util.Map;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.brewops.backend.service.ProductDemandForecastService;

@RestController
@RequestMapping("/api/ai/product-demand")
public class ProductDemandForecastController {

    private final ProductDemandForecastService forecastService;

    public ProductDemandForecastController(
            ProductDemandForecastService forecastService) {
        this.forecastService = forecastService;
    }

    @GetMapping("/forecast/global")
    public Map<String, Object> forecastGlobalProductDemand(
            @RequestParam(defaultValue = "90") int historyDays,
            @RequestParam(defaultValue = "7") int forecastDays,
            Authentication authentication) {

        return forecastService.forecastGlobalProductDemand(
                authentication.getName(),
                historyDays,
                forecastDays
        );
    }

    @GetMapping("/forecast/branch/{branchId}")
    public Map<String, Object> forecastBranchProductDemand(
            @PathVariable Long branchId,
            @RequestParam(defaultValue = "90") int historyDays,
            @RequestParam(defaultValue = "7") int forecastDays,
            Authentication authentication) {

        return forecastService.forecastBranchProductDemand(
                authentication.getName(),
                branchId,
                historyDays,
                forecastDays
        );
    }
}
