package com.brewops.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DailySalesAnalyticsResponse(
        LocalDate date,
        Long completedOrders,
        BigDecimal revenue
) {
}