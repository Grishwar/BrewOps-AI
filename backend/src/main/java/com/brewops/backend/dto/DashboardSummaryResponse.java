
package com.brewops.backend.dto;

import java.math.BigDecimal;

public class DashboardSummaryResponse {

    private long totalBranches;
    private long activeBranches;
    private long totalOrders;
    private long completedOrders;
    private long pendingOrders;
    private BigDecimal totalRevenue;

    private long activeStaff;
    private long availableProducts;
    private BigDecimal growthRate;

    public DashboardSummaryResponse(
            long totalBranches,
            long activeBranches,
            long totalOrders,
            long completedOrders,
            long pendingOrders,
            BigDecimal totalRevenue,
            long activeStaff,
            long availableProducts,
            BigDecimal growthRate) {

        this.totalBranches = totalBranches;
        this.activeBranches = activeBranches;
        this.totalOrders = totalOrders;
        this.completedOrders = completedOrders;
        this.pendingOrders = pendingOrders;
        this.totalRevenue = totalRevenue;
        this.activeStaff = activeStaff;
        this.availableProducts = availableProducts;
        this.growthRate = growthRate;
    }

    public long getTotalBranches() {
        return totalBranches;
    }

    public long getActiveBranches() {
        return activeBranches;
    }

    public long getTotalOrders() {
        return totalOrders;
    }

    public long getCompletedOrders() {
        return completedOrders;
    }

    public long getPendingOrders() {
        return pendingOrders;
    }

    public BigDecimal getTotalRevenue() {
        return totalRevenue;
    }

    public long getActiveStaff() {
        return activeStaff;
    }

    public long getAvailableProducts() {
        return availableProducts;
    }

    public BigDecimal getGrowthRate() {
        return growthRate;
    }
}
