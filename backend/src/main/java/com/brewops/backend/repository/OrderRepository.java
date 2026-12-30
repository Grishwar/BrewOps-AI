
package com.brewops.backend.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.brewops.backend.entity.Order;

import jakarta.persistence.LockModeType;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    // Fetch customer and branch with customer orders
    @EntityGraph(attributePaths = {"branch", "customer"})
    List<Order> findByCustomer_Id(Long customerId);

    // Fetch customer and branch with branch orders
    @EntityGraph(attributePaths = {"branch", "customer"})
    List<Order> findByBranch_Id(Long branchId);

    // Fetch customer and branch with paginated orders
    @Override
    @EntityGraph(attributePaths = {"branch", "customer"})
    Page<Order> findAll(Pageable pageable);

    // Lock an order row while updating its status.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Order o WHERE o.id = :orderId")
    Optional<Order> findByIdForUpdate(
            @Param("orderId") Long orderId);

    // AI: Daily completed sales across all branches
    @Query(value = """
            SELECT CAST(created_at AS DATE), SUM(total_amount)
            FROM orders
            WHERE status = 'COMPLETED'
              AND created_at >= :startDate
            GROUP BY CAST(created_at AS DATE)
            ORDER BY CAST(created_at AS DATE)
            """, nativeQuery = true)
    List<Object[]> findDailyCompletedSales(
            @Param("startDate") LocalDateTime startDate);

    // AI: Daily completed sales for a specific branch
    @Query(value = """
            SELECT CAST(created_at AS DATE), SUM(total_amount)
            FROM orders
            WHERE status = 'COMPLETED'
              AND branch_id = :branchId
              AND created_at >= :startDate
            GROUP BY CAST(created_at AS DATE)
            ORDER BY CAST(created_at AS DATE)
            """, nativeQuery = true)
    List<Object[]> findDailyCompletedSalesByBranch(
            @Param("branchId") Long branchId,
            @Param("startDate") LocalDateTime startDate);
}
