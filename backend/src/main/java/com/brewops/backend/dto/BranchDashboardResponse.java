package com.brewops.backend.dto;

import java.math.BigDecimal;

public class BranchDashboardResponse {

    private Long branchId;
    private String branchName;
    private long totalOrders;
    private long completedOrders;
    private BigDecimal totalRevenue;

    public BranchDashboardResponse(
            Long branchId,
            String branchName,
            long totalOrders,
            long completedOrders,
            BigDecimal totalRevenue) {

        this.branchId = branchId;
        this.branchName = branchName;
        this.totalOrders = totalOrders;
        this.completedOrders = completedOrders;
        this.totalRevenue = totalRevenue;
    }

    public Long getBranchId() {
        return branchId;
    }

    public String getBranchName() {
        return branchName;
    }

    public long getTotalOrders() {
        return totalOrders;
    }

    public long getCompletedOrders() {
        return completedOrders;
    }

    public BigDecimal getTotalRevenue() {
        return totalRevenue;
    }
}