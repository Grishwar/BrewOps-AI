
package com.brewops.backend.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.brewops.backend.service.ProductIngredientDemandService;

@RestController
@RequestMapping("/api/ai/product-demand/ingredients")
public class ProductIngredientDemandController {

    private final ProductIngredientDemandService ingredientDemandService;

    public ProductIngredientDemandController(
            ProductIngredientDemandService ingredientDemandService) {

        this.ingredientDemandService = ingredientDemandService;
    }

    @GetMapping("/global")
    public ResponseEntity<Map<String, Object>> getGlobalIngredientDemand(
            Authentication authentication,
            @RequestParam(defaultValue = "90") int historyDays,
            @RequestParam(defaultValue = "7") int forecastDays) {

        return ResponseEntity.ok(
                ingredientDemandService.getGlobalIngredientDemand(
                        authentication.getName(),
                        historyDays,
                        forecastDays
                )
        );
    }

    @GetMapping("/branch/{branchId}")
    public ResponseEntity<Map<String, Object>> getBranchIngredientDemand(
            Authentication authentication,
            @PathVariable Long branchId,
            @RequestParam(defaultValue = "90") int historyDays,
            @RequestParam(defaultValue = "7") int forecastDays) {

        return ResponseEntity.ok(
                ingredientDemandService.getBranchIngredientDemand(
                        authentication.getName(),
                        branchId,
                        historyDays,
                        forecastDays
                )
        );
    }
}
