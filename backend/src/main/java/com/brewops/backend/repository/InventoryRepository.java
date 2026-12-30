
package com.brewops.backend.repository;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.brewops.backend.entity.Inventory;

import jakarta.persistence.LockModeType;

@Repository
public interface InventoryRepository
        extends JpaRepository<Inventory, Long> {

    // Find inventory for a particular branch
    List<Inventory> findByBranch_Id(Long branchId);

    // Find inventory by branch and ingredient
    Optional<Inventory> findByBranch_IdAndIngredient_Id(
            Long branchId,
            Long ingredientId
    );

    // Find inventory with a database write lock
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT i
            FROM Inventory i
            WHERE i.branch.id = :branchId
            AND i.ingredient.id = :ingredientId
            """)
    Optional<Inventory> findByBranchAndIngredientForUpdate(
            @Param("branchId") Long branchId,
            @Param("ingredientId") Long ingredientId
    );

    // Find inventory across multiple branches
    List<Inventory> findByBranch_IdIn(Collection<Long> branchIds);

    // Find all ingredients below minimum stock level
    List<Inventory> findByAvailableQuantityLessThanEqual(
            BigDecimal minimumStockLevel
    );
}
