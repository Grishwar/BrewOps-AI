package com.brewops.backend.dto;

import java.math.BigDecimal;

public record HourlySalesResponse(
        Integer hour,
        Long completedOrders,
        BigDecimal revenue
) {
}