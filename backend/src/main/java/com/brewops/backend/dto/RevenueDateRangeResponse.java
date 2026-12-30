
package com.brewops.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public class RevenueDateRangeResponse {

    private LocalDate startDate;
    private LocalDate endDate;
    private BigDecimal totalRevenue;

    public RevenueDateRangeResponse(
            LocalDate startDate,
            LocalDate endDate,
            BigDecimal totalRevenue) {

        this.startDate = startDate;
        this.endDate = endDate;
        this.totalRevenue = totalRevenue;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public BigDecimal getTotalRevenue() {
        return totalRevenue;
    }
}
