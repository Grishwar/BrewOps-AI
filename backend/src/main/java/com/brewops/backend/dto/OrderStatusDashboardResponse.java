package com.brewops.backend.dto;

public class OrderStatusDashboardResponse {

    private String status;
    private long count;

    public OrderStatusDashboardResponse(String status, long count) {
        this.status = status;
        this.count = count;
    }

    public String getStatus() {
        return status;
    }

    public long getCount() {
        return count;
    }
}