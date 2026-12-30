package com.brewops.backend.dto;

import java.math.BigDecimal;

public record ProductSalesResponse(
        Long productId,
        String productName,
        Long quantitySold,
        BigDecimal revenue
) {
}