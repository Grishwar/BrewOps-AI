package com.brewops.backend.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;

import com.brewops.backend.dto.TopSellingProductResponse;
import com.brewops.backend.repository.TopSellingProductRepository;

@Service
public class TopSellingProductService {

    private final TopSellingProductRepository repository;

    public TopSellingProductService(
            TopSellingProductRepository repository) {
        this.repository = repository;
    }

    public List<TopSellingProductResponse> getTopSellingProducts() {

        List<Object[]> results = repository.findTopSellingProducts();

        return results.stream()
                .map(row -> new TopSellingProductResponse(
                        ((Number) row[0]).longValue(),
                        (String) row[1],
                        ((Number) row[2]).longValue(),
                        row[3] == null
                                ? BigDecimal.ZERO
                                : (BigDecimal) row[3]
                ))
                .toList();
    }
}