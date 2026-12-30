
package com.brewops.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.brewops.backend.entity.Order;

@Repository
public interface MonthlyRevenueRepository
        extends JpaRepository<Order, Long> {

    // Global monthly revenue - SUPER_ADMIN and BUSINESS_ANALYST
    @Query("""
            SELECT
                YEAR(o.createdAt),
                MONTH(o.createdAt),
                COALESCE(SUM(o.totalAmount), 0)
            FROM Order o
            WHERE o.status =
                com.brewops.backend.entity.OrderStatus.COMPLETED
            GROUP BY YEAR(o.createdAt), MONTH(o.createdAt)
            ORDER BY YEAR(o.createdAt), MONTH(o.createdAt)
            """)
    List<Object[]> findMonthlyRevenue();

    // Branch-specific monthly revenue
    @Query("""
            SELECT
                YEAR(o.createdAt),
                MONTH(o.createdAt),
                COALESCE(SUM(o.totalAmount), 0)
            FROM Order o
            WHERE o.branch.id = :branchId
            AND o.status =
                com.brewops.backend.entity.OrderStatus.COMPLETED
            GROUP BY YEAR(o.createdAt), MONTH(o.createdAt)
            ORDER BY YEAR(o.createdAt), MONTH(o.createdAt)
            """)
    List<Object[]> findMonthlyRevenueByBranch(
            @Param("branchId") Long branchId
    );
}
