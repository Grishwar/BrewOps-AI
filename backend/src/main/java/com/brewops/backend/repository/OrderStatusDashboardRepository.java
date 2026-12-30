package com.brewops.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.brewops.backend.entity.Order;

@Repository
public interface OrderStatusDashboardRepository
        extends JpaRepository<Order, Long> {

    @Query("""
            SELECT o.status, COUNT(o)
            FROM Order o
            GROUP BY o.status
            """)
    List<Object[]> countOrdersGroupedByStatus();
}