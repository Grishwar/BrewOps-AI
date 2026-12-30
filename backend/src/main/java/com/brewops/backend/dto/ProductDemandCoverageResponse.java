package com.brewops.backend.dto;

import java.time.LocalDate;

public class ProductDemandCoverageResponse {

    private final Long branchId;
    private final String branchName;
    private final Long productId;
    private final String productName;
    private final Long recordedDays;
    private final Long totalQuantitySold;
    private final LocalDate firstRecordedDate;
    private final LocalDate latestRecordedDate;
    private final int minimumRequiredDays;
    private final boolean forecastEligible;

    public ProductDemandCoverageResponse(
            Long branchId,
            String branchName,
            Long productId,
            String productName,
            Long recordedDays,
            Long totalQuantitySold,
            LocalDate firstRecordedDate,
            LocalDate latestRecordedDate,
            int minimumRequiredDays,
            boolean forecastEligible) {

        this.branchId = branchId;
        this.branchName = branchName;
        this.productId = productId;
        this.productName = productName;
        this.recordedDays = recordedDays;
        this.totalQuantitySold = totalQuantitySold;
        this.firstRecordedDate = firstRecordedDate;
        this.latestRecordedDate = latestRecordedDate;
        this.minimumRequiredDays = minimumRequiredDays;
        this.forecastEligible = forecastEligible;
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

    public Long getRecordedDays() {
        return recordedDays;
    }

    public Long getTotalQuantitySold() {
        return totalQuantitySold;
    }

    public LocalDate getFirstRecordedDate() {
        return firstRecordedDate;
    }

    public LocalDate getLatestRecordedDate() {
        return latestRecordedDate;
    }

    public int getMinimumRequiredDays() {
        return minimumRequiredDays;
    }

    public boolean isForecastEligible() {
        return forecastEligible;
    }
}