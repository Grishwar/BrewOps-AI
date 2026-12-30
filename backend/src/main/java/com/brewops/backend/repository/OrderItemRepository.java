
package com.brewops.backend.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.brewops.backend.entity.OrderItem;

@Repository
public interface OrderItemRepository
        extends JpaRepository<OrderItem, Long> {

    // Find all items belonging to one order
    @EntityGraph(attributePaths = "product")
    List<OrderItem> findByOrder_Id(Long orderId);

    // Fetch items and products for multiple orders in one query
    @EntityGraph(attributePaths = "product")
    List<OrderItem> findByOrder_IdIn(Collection<Long> orderIds);
}
