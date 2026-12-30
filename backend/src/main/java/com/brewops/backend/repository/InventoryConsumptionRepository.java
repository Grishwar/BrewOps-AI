
package com.brewops.backend.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.brewops.backend.entity.InventoryTransaction;

@Repository
public interface InventoryConsumptionRepository
        extends JpaRepository<InventoryTransaction, Long> {

    // Existing cumulative ingredient consumption.
    @Query("""
            SELECT
                t.branch.id,
                t.branch.branchName,
                t.ingredient.id,
                t.ingredient.ingredientName,
                t.ingredient.unit,
                SUM(t.quantity)
            FROM InventoryTransaction t
            WHERE t.transactionType =
                com.brewops.backend.entity.InventoryTransactionType.ORDER_DEDUCTION
            GROUP BY
                t.branch.id,
                t.branch.branchName,
                t.ingredient.id,
                t.ingredient.ingredientName,
                t.ingredient.unit
            ORDER BY t.branch.id, t.ingredient.ingredientName
            """)
    List<Object[]> findIngredientConsumption();

    // Daily ingredient consumption within a date range.
    @Query("""
            SELECT
                t.branch.id,
                t.branch.branchName,
                t.ingredient.id,
                t.ingredient.ingredientName,
                t.ingredient.unit,
                FUNCTION('DATE', t.createdAt),
                SUM(t.quantity)
            FROM InventoryTransaction t
            WHERE t.transactionType =
                com.brewops.backend.entity.InventoryTransactionType.ORDER_DEDUCTION
            AND t.createdAt >= :startDate
            AND t.createdAt < :endDate
            GROUP BY
                t.branch.id,
                t.branch.branchName,
                t.ingredient.id,
                t.ingredient.ingredientName,
                t.ingredient.unit,
                FUNCTION('DATE', t.createdAt)
            ORDER BY
                t.branch.id,
                t.ingredient.ingredientName,
                FUNCTION('DATE', t.createdAt)
            """)
    List<Object[]> findDailyIngredientConsumption(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );
}
