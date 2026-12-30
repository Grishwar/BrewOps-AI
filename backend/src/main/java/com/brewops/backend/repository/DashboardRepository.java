
package com.brewops.backend.repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.brewops.backend.entity.Order;

@Repository
public interface DashboardRepository extends JpaRepository<Order, Long> {

    // Global dashboard queries
    @Query("SELECT COUNT(o) FROM Order o")
    long countTotalOrders();

    @Query("""
            SELECT COUNT(o)
            FROM Order o
            WHERE o.status =
                com.brewops.backend.entity.OrderStatus.COMPLETED
            """)
    long countCompletedOrders();

    @Query("""
            SELECT COUNT(o)
            FROM Order o
            WHERE o.status IN (
                com.brewops.backend.entity.OrderStatus.PENDING,
                com.brewops.backend.entity.OrderStatus.CONFIRMED,
                com.brewops.backend.entity.OrderStatus.PREPARING,
                com.brewops.backend.entity.OrderStatus.READY
            )
            """)
    long countPendingOrders();

    @Query("""
            SELECT COALESCE(SUM(o.totalAmount), 0)
            FROM Order o
            WHERE o.status =
                com.brewops.backend.entity.OrderStatus.COMPLETED
            """)
    BigDecimal calculateTotalRevenue();

    @Query("""
            SELECT COALESCE(SUM(o.totalAmount), 0)
            FROM Order o
            WHERE o.status =
                com.brewops.backend.entity.OrderStatus.COMPLETED
            AND o.createdAt >= :startDate
            AND o.createdAt < :endDate
            """)
    BigDecimal calculateRevenueBetweenDates(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );

    // Branch-specific dashboard queries
    @Query("""
            SELECT COUNT(o)
            FROM Order o
            WHERE o.branch.id = :branchId
            """)
    long countTotalOrdersByBranch(
            @Param("branchId") Long branchId
    );

    @Query("""
            SELECT COUNT(o)
            FROM Order o
            WHERE o.branch.id = :branchId
            AND o.status =
                com.brewops.backend.entity.OrderStatus.COMPLETED
            """)
    long countCompletedOrdersByBranch(
            @Param("branchId") Long branchId
    );

    @Query("""
            SELECT COUNT(o)
            FROM Order o
            WHERE o.branch.id = :branchId
            AND o.status IN (
                com.brewops.backend.entity.OrderStatus.PENDING,
                com.brewops.backend.entity.OrderStatus.CONFIRMED,
                com.brewops.backend.entity.OrderStatus.PREPARING,
                com.brewops.backend.entity.OrderStatus.READY
            )
            """)
    long countPendingOrdersByBranch(
            @Param("branchId") Long branchId
    );

    @Query("""
            SELECT COALESCE(SUM(o.totalAmount), 0)
            FROM Order o
            WHERE o.branch.id = :branchId
            AND o.status =
                com.brewops.backend.entity.OrderStatus.COMPLETED
            """)
    BigDecimal calculateTotalRevenueByBranch(
            @Param("branchId") Long branchId
    );

    @Query("""
            SELECT COALESCE(SUM(o.totalAmount), 0)
            FROM Order o
            WHERE o.branch.id = :branchId
            AND o.status =
                com.brewops.backend.entity.OrderStatus.COMPLETED
            AND o.createdAt >= :startDate
            AND o.createdAt < :endDate
            """)
    BigDecimal calculateRevenueByBranchBetweenDates(
            @Param("branchId") Long branchId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );
}
