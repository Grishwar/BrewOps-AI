
package com.brewops.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.brewops.backend.entity.Inventory;

@Repository
public interface LowStockDashboardRepository
        extends JpaRepository<Inventory, Long> {

    @Query("""
            SELECT i
            FROM Inventory i
            WHERE i.availableQuantity <= i.minimumStockLevel
            ORDER BY i.availableQuantity ASC
            """)
    List<Inventory> findLowStockItems();

    List<Inventory> findByBranch_IdIn(List<Long> branchIds);
}
