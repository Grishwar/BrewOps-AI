
package com.brewops.backend.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.brewops.backend.entity.InventoryTransaction;
import com.brewops.backend.entity.InventoryTransactionType;

@Repository
public interface InventoryTransactionRepository
        extends JpaRepository<InventoryTransaction, Long> {

    List<InventoryTransaction> findByBranch_Id(Long branchId);

    List<InventoryTransaction> findByIngredient_Id(Long ingredientId);

    List<InventoryTransaction> findByBranch_IdAndIngredient_Id(
            Long branchId,
            Long ingredientId
    );

    // Find transactions across assigned branches
    List<InventoryTransaction> findByBranch_IdIn(
            List<Long> branchIds
    );

    // Find ingredient transactions only within assigned branches
    List<InventoryTransaction> findByBranch_IdInAndIngredient_Id(
            List<Long> branchIds,
            Long ingredientId
    );

    // Retrieve actual ingredient deductions for a branch
    // within a selected historical date range.
    List<InventoryTransaction>
            findByBranch_IdAndTransactionTypeAndCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtAsc(
                    Long branchId,
                    InventoryTransactionType transactionType,
                    LocalDateTime startDate,
                    LocalDateTime endDate
            );
}
