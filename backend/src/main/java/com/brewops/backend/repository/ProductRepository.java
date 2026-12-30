
package com.brewops.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.brewops.backend.entity.Product;

@Repository
public interface ProductRepository
        extends JpaRepository<Product, Long> {

    // Find product using product code
    Optional<Product> findByProductCode(String productCode);

    // Check whether product code already exists
    boolean existsByProductCode(String productCode);

    // Find products by category
    List<Product> findByCategoryIgnoreCase(String category);

    // Find all available products
    List<Product> findByAvailableTrue();

    // Count all available products
    long countByAvailableTrue();
}
