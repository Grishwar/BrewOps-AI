package com.brewops.backend.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.brewops.backend.dto.TopSellingProductResponse;
import com.brewops.backend.service.TopSellingProductService;

@RestController
@RequestMapping("/api/dashboard")
public class TopSellingProductController {

    private final TopSellingProductService service;

    public TopSellingProductController(
            TopSellingProductService service) {
        this.service = service;
    }

    @GetMapping("/top-selling-products")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BUSINESS_ANALYST')")
    public ResponseEntity<List<TopSellingProductResponse>>
            getTopSellingProducts() {

        return ResponseEntity.ok(
                service.getTopSellingProducts()
        );
    }
}