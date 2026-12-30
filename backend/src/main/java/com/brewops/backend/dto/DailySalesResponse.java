package com.brewops.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public class DailySalesResponse {

    private final LocalDate date;
    private final BigDecimal revenue;

    public DailySalesResponse(
            LocalDate date,
            BigDecimal revenue) {
        this.date = date;
        this.revenue = revenue;
    }

    public LocalDate getDate() {
        return date;
    }

    public BigDecimal getRevenue() {
        return revenue;
    }
}