package com.brewops.backend.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.brewops.backend.dto.OrderStatusDashboardResponse;
import com.brewops.backend.entity.OrderStatus;
import com.brewops.backend.repository.OrderStatusDashboardRepository;

@Service
public class OrderStatusDashboardService {

    private final OrderStatusDashboardRepository repository;

    public OrderStatusDashboardService(
            OrderStatusDashboardRepository repository) {
        this.repository = repository;
    }

    public List<OrderStatusDashboardResponse> getOrderStatusSummary() {

        List<Object[]> results =
                repository.countOrdersGroupedByStatus();

        List<OrderStatusDashboardResponse> response =
                new ArrayList<>();

        for (OrderStatus status : OrderStatus.values()) {

            long count = results.stream()
                    .filter(row -> row[0] == status)
                    .mapToLong(row -> ((Number) row[1]).longValue())
                    .findFirst()
                    .orElse(0L);

            response.add(
                    new OrderStatusDashboardResponse(
                            status.name(),
                            count
                    )
            );
        }

        return response;
    }
}