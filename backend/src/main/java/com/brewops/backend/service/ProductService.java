
package com.brewops.backend.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.brewops.backend.dto.ProductRequest;
import com.brewops.backend.dto.ProductResponse;
import com.brewops.backend.entity.Product;
import com.brewops.backend.exception.ResourceNotFoundException;
import com.brewops.backend.repository.ProductRepository;

@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    // 1. Create product
    public ProductResponse createProduct(ProductRequest request) {

        String productCode = request.getProductCode()
                .trim().toUpperCase();

        if (productRepository.existsByProductCode(productCode)) {
            throw new RuntimeException("Product code already exists");
        }

        Product product = new Product();

        product.setProductName(request.getProductName().trim());
        product.setProductCode(productCode);
        product.setDescription(request.getDescription());
        product.setCategory(request.getCategory().trim());
        product.setPrice(request.getPrice());
        product.setImageUrl(request.getImageUrl());
        product.setAvailable(true);

        Product savedProduct = productRepository.save(product);

        return convertToResponse(savedProduct);
    }

    // 2. Get all products
    public List<ProductResponse> getAllProducts() {

        return productRepository.findAll()
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    // 3. Get product by ID
    public ProductResponse getProductById(Long id) {

        Product product = productRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Product not found with ID: " + id
                        ));

        return convertToResponse(product);
    }

    // 4. Get products by category
    public List<ProductResponse> getProductsByCategory(
            String category) {

        return productRepository
                .findByCategoryIgnoreCase(category)
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    // 5. Get available products
    public List<ProductResponse> getAvailableProducts() {

        return productRepository.findByAvailableTrue()
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    // 6. Update product
    public ProductResponse updateProduct(
            Long id, ProductRequest request) {

        Product product = productRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Product not found with ID: " + id
                        ));

        String productCode = request.getProductCode()
                .trim().toUpperCase();

        if (!product.getProductCode().equals(productCode)
                && productRepository.existsByProductCode(productCode)) {

            throw new RuntimeException(
                    "Product code already exists"
            );
        }

        product.setProductName(request.getProductName().trim());
        product.setProductCode(productCode);
        product.setDescription(request.getDescription());
        product.setCategory(request.getCategory().trim());
        product.setPrice(request.getPrice());
        product.setImageUrl(request.getImageUrl());

        Product updatedProduct = productRepository.save(product);

        return convertToResponse(updatedProduct);
    }

    // 7. Deactivate product (soft delete)
    @Transactional
    public String deactivateProduct(Long id) {

        Product product = productRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Product not found with ID: " + id
                        ));

        if (!product.isAvailable()) {
            throw new RuntimeException(
                    "Product is already unavailable"
            );
        }

        product.setAvailable(false);

        productRepository.save(product);

        return "Product deactivated successfully";
    }

    // Convert Entity to Response DTO
    private ProductResponse convertToResponse(Product product) {

        return new ProductResponse(
                product.getId(),
                product.getProductName(),
                product.getProductCode(),
                product.getDescription(),
                product.getCategory(),
                product.getPrice(),
                product.getImageUrl(),
                product.isAvailable(),
                product.getCreatedAt(),
                product.getUpdatedAt()
        );
    }
}
