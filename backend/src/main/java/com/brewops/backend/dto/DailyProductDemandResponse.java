
package com.brewops.backend.dto;

import java.time.LocalDate;

public class DailyProductDemandResponse {

    private final Long branchId;
    private final String branchName;
    private final Long productId;
    private final String productName;
    private final LocalDate date;
    private final Long quantitySold;

    public DailyProductDemandResponse(
            Long branchId,
            String branchName,
            Long productId,
            String productName,
            LocalDate date,
            Long quantitySold) {

        this.branchId = branchId;
        this.branchName = branchName;
        this.productId = productId;
        this.productName = productName;
        this.date = date;
        this.quantitySold = quantitySold;
    }

    public Long getBranchId() {
        return branchId;
    }

    public String getBranchName() {
        return branchName;
    }

    public Long getProductId() {
        return productId;
    }

    public String getProductName() {
        return productName;
    }

    public LocalDate getDate() {
        return date;
    }

    public Long getQuantitySold() {
        return quantitySold;
    }
}
