
package com.brewops.backend.controller;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.brewops.backend.dto.OrderRequest;
import com.brewops.backend.dto.OrderResponse;
import com.brewops.backend.dto.OrderStatusRequest;
import com.brewops.backend.service.OrderService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    // 1. Create an order (CUSTOMER only)

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CUSTOMER')")
    public OrderResponse createOrder(
            @Valid @RequestBody OrderRequest request,
            Authentication authentication) {

        return orderService.createOrder(
                request,
                authentication.getName()
        );
    }

    // 2. Get all orders (SUPER_ADMIN and BUSINESS_ANALYST only)

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BUSINESS_ANALYST')")
    public PagedModel<OrderResponse> getAllOrders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        if (page < 0) {
            throw new IllegalArgumentException(
                    "Page number cannot be negative"
            );
        }

        if (size < 1 || size > 100) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and 100"
            );
        }

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        Page<OrderResponse> orders =
                orderService.getAllOrders(pageable);

        return new PagedModel<>(orders);
    }

    // 3. Get order by ID (internal staff and management roles)

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BRANCH_MANAGER', 'STAFF', 'BUSINESS_ANALYST')")
    public OrderResponse getOrderById(
            @PathVariable Long id,
            Authentication authentication) {

        return orderService.getOrderById(
                id,
                authentication.getName()
        );
    }

    // 4. Get logged-in customer's own orders (CUSTOMER only)

    @GetMapping("/my")
    @PreAuthorize("hasRole('CUSTOMER')")
    public List<OrderResponse> getMyOrders(
            Authentication authentication) {

        return orderService.getCustomerOrdersByEmail(
                authentication.getName()
        );
    }

    // 5. Get branch orders (internal staff and management roles)

    @GetMapping("/branch/{branchId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BRANCH_MANAGER', 'STAFF', 'BUSINESS_ANALYST')")
    public List<OrderResponse> getBranchOrders(
            @PathVariable Long branchId,
            Authentication authentication) {

        return orderService.getBranchOrders(
                branchId,
                authentication.getName()
        );
    }

    // 6. Update order status (SUPER_ADMIN, BRANCH_MANAGER, STAFF)

    @PutMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BRANCH_MANAGER', 'STAFF')")
    public OrderResponse updateOrderStatus(
            @PathVariable Long id,
            @Valid @RequestBody OrderStatusRequest request,
            Authentication authentication) {

        return orderService.updateOrderStatus(
                id,
                request.getStatus(),
                authentication.getName()
        );
    }
}
