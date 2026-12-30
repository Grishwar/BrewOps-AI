package com.brewops.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.brewops.backend.entity.OrderItem;

@Repository
public interface TopSellingProductRepository
        extends JpaRepository<OrderItem, Long> {

    @Query("""
            SELECT
                oi.product.id,
                oi.product.productName,
                SUM(oi.quantity),
                SUM(oi.subtotal)
            FROM OrderItem oi
            WHERE oi.order.status =
                com.brewops.backend.entity.OrderStatus.COMPLETED
            GROUP BY oi.product.id, oi.product.productName
            ORDER BY SUM(oi.quantity) DESC
            """)
    List<Object[]> findTopSellingProducts();
}