package com.brewops.backend.dto;

import java.math.BigDecimal;

public class TopSellingProductResponse {

    private Long productId;
    private String productName;
    private long totalQuantitySold;
    private BigDecimal totalRevenue;

    public TopSellingProductResponse(
            Long productId,
            String productName,
            long totalQuantitySold,
            BigDecimal totalRevenue) {

        this.productId = productId;
        this.productName = productName;
        this.totalQuantitySold = totalQuantitySold;
        this.totalRevenue = totalRevenue;
    }

    public Long getProductId() {
        return productId;
    }

    public String getProductName() {
        return productName;
    }

    public long getTotalQuantitySold() {
        return totalQuantitySold;
    }

    public BigDecimal getTotalRevenue() {
        return totalRevenue;
    }
}