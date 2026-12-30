
package com.brewops.backend.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.brewops.backend.entity.OrderItem;

@Repository
public interface ProductDemandHistoryRepository
        extends JpaRepository<OrderItem, Long> {

    // Daily product demand across all branches.
    @Query("""
            SELECT
                o.branch.id,
                o.branch.branchName,
                p.id,
                p.productName,
                CAST(o.createdAt AS LocalDate),
                SUM(oi.quantity)
            FROM OrderItem oi
            JOIN oi.order o
            JOIN oi.product p
            WHERE o.status =
                com.brewops.backend.entity.OrderStatus.COMPLETED
            AND o.createdAt >= :startDate
            AND o.createdAt < :endDate
            GROUP BY
                o.branch.id,
                o.branch.branchName,
                p.id,
                p.productName,
                CAST(o.createdAt AS LocalDate)
            ORDER BY
                o.branch.id,
                p.productName,
                CAST(o.createdAt AS LocalDate)
            """)
    List<Object[]> findGlobalDailyProductDemand(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );

    // Daily product demand for a specific branch.
    @Query("""
            SELECT
                o.branch.id,
                o.branch.branchName,
                p.id,
                p.productName,
                CAST(o.createdAt AS LocalDate),
                SUM(oi.quantity)
            FROM OrderItem oi
            JOIN oi.order o
            JOIN oi.product p
            WHERE o.branch.id = :branchId
            AND o.status =
                com.brewops.backend.entity.OrderStatus.COMPLETED
            AND o.createdAt >= :startDate
            AND o.createdAt < :endDate
            GROUP BY
                o.branch.id,
                o.branch.branchName,
                p.id,
                p.productName,
                CAST(o.createdAt AS LocalDate)
            ORDER BY
                p.productName,
                CAST(o.createdAt AS LocalDate)
            """)
    List<Object[]> findBranchDailyProductDemand(
            @Param("branchId") Long branchId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );
}
