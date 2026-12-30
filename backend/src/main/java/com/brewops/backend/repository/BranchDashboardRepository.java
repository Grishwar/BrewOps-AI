package com.brewops.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.brewops.backend.entity.Order;

@Repository
public interface BranchDashboardRepository
        extends JpaRepository<Order, Long> {

    @Query("""
            SELECT
                b.id,
                b.branchName,
                COUNT(o),
                SUM(
                    CASE
                        WHEN o.status =
                            com.brewops.backend.entity.OrderStatus.COMPLETED
                        THEN 1
                        ELSE 0
                    END
                ),
                SUM(
                    CASE
                        WHEN o.status =
                            com.brewops.backend.entity.OrderStatus.COMPLETED
                        THEN o.totalAmount
                        ELSE 0
                    END
                )
            FROM Branch b
            LEFT JOIN Order o ON o.branch = b
            GROUP BY b.id, b.branchName
            ORDER BY b.id
            """)
    List<Object[]> findBranchPerformance();
}
