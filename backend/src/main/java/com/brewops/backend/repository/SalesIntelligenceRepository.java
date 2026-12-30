
package com.brewops.backend.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.brewops.backend.entity.Order;

@Repository
public interface SalesIntelligenceRepository
        extends JpaRepository<Order, Long> {

    // Daily revenue - Global
    @Query("""
            SELECT
                CAST(o.createdAt AS LocalDate),
                COUNT(o),
                COALESCE(SUM(o.totalAmount), 0)
            FROM Order o
            WHERE o.status =
                com.brewops.backend.entity.OrderStatus.COMPLETED
            AND o.createdAt >= :startDate
            AND o.createdAt < :endDate
            GROUP BY CAST(o.createdAt AS LocalDate)
            ORDER BY CAST(o.createdAt AS LocalDate)
            """)
    List<Object[]> findGlobalDailySales(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );

    // Daily revenue - Branch
    @Query("""
            SELECT
                CAST(o.createdAt AS LocalDate),
                COUNT(o),
                COALESCE(SUM(o.totalAmount), 0)
            FROM Order o
            WHERE o.branch.id = :branchId
            AND o.status =
                com.brewops.backend.entity.OrderStatus.COMPLETED
            AND o.createdAt >= :startDate
            AND o.createdAt < :endDate
            GROUP BY CAST(o.createdAt AS LocalDate)
            ORDER BY CAST(o.createdAt AS LocalDate)
            """)
    List<Object[]> findBranchDailySales(
            @Param("branchId") Long branchId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );

    // Product sales - Global
    @Query("""
            SELECT
                p.id,
                p.productName,
                SUM(oi.quantity),
                COALESCE(SUM(oi.subtotal), 0)
            FROM OrderItem oi
            JOIN oi.order o
            JOIN oi.product p
            WHERE o.status =
                com.brewops.backend.entity.OrderStatus.COMPLETED
            AND o.createdAt >= :startDate
            AND o.createdAt < :endDate
            GROUP BY p.id, p.productName
            ORDER BY SUM(oi.quantity) DESC
            """)
    List<Object[]> findGlobalProductSales(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );

    // Product sales - Branch
    @Query("""
            SELECT
                p.id,
                p.productName,
                SUM(oi.quantity),
                COALESCE(SUM(oi.subtotal), 0)
            FROM OrderItem oi
            JOIN oi.order o
            JOIN oi.product p
            WHERE o.branch.id = :branchId
            AND o.status =
                com.brewops.backend.entity.OrderStatus.COMPLETED
            AND o.createdAt >= :startDate
            AND o.createdAt < :endDate
            GROUP BY p.id, p.productName
            ORDER BY SUM(oi.quantity) DESC
            """)
    List<Object[]> findBranchProductSales(
            @Param("branchId") Long branchId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );

    // Hourly sales - Global
    @Query("""
            SELECT
                HOUR(o.createdAt),
                COUNT(o),
                COALESCE(SUM(o.totalAmount), 0)
            FROM Order o
            WHERE o.status =
                com.brewops.backend.entity.OrderStatus.COMPLETED
            AND o.createdAt >= :startDate
            AND o.createdAt < :endDate
            GROUP BY HOUR(o.createdAt)
            ORDER BY HOUR(o.createdAt)
            """)
    List<Object[]> findGlobalHourlySales(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );

    // Hourly sales - Branch
    @Query("""
            SELECT
                HOUR(o.createdAt),
                COUNT(o),
                COALESCE(SUM(o.totalAmount), 0)
            FROM Order o
            WHERE o.branch.id = :branchId
            AND o.status =
                com.brewops.backend.entity.OrderStatus.COMPLETED
            AND o.createdAt >= :startDate
            AND o.createdAt < :endDate
            GROUP BY HOUR(o.createdAt)
            ORDER BY HOUR(o.createdAt)
            """)
    List<Object[]> findBranchHourlySales(
            @Param("branchId") Long branchId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );
}
