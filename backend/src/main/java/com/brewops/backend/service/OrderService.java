
package com.brewops.backend.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.brewops.backend.dto.OrderItemRequest;
import com.brewops.backend.dto.OrderRequest;
import com.brewops.backend.dto.OrderResponse;
import com.brewops.backend.entity.Branch;
import com.brewops.backend.entity.Inventory;
import com.brewops.backend.entity.InventoryTransactionType;
import com.brewops.backend.entity.Order;
import com.brewops.backend.entity.OrderItem;
import com.brewops.backend.entity.OrderStatus;
import com.brewops.backend.entity.Product;
import com.brewops.backend.entity.Recipe;
import com.brewops.backend.entity.RecipeIngredient;
import com.brewops.backend.entity.User;
import com.brewops.backend.exception.InsufficientStockException;
import com.brewops.backend.exception.ResourceNotFoundException;
import com.brewops.backend.repository.BranchRepository;
import com.brewops.backend.repository.BranchStaffRepository;
import com.brewops.backend.repository.InventoryRepository;
import com.brewops.backend.repository.OrderItemRepository;
import com.brewops.backend.repository.OrderRepository;
import com.brewops.backend.repository.ProductRepository;
import com.brewops.backend.repository.RecipeIngredientRepository;
import com.brewops.backend.repository.RecipeRepository;
import com.brewops.backend.repository.UserRepository;

@Service
@Transactional
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final BranchRepository branchRepository;
    private final BranchStaffRepository branchStaffRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final RecipeRepository recipeRepository;
    private final RecipeIngredientRepository recipeIngredientRepository;
    private final InventoryRepository inventoryRepository;
    private final InventoryTransactionService transactionService;
    private final NotificationService notificationService;

    public OrderService(
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            BranchRepository branchRepository,
            BranchStaffRepository branchStaffRepository,
            ProductRepository productRepository,
            UserRepository userRepository,
            RecipeRepository recipeRepository,
            RecipeIngredientRepository recipeIngredientRepository,
            InventoryRepository inventoryRepository,
            InventoryTransactionService transactionService,
            NotificationService notificationService) {

        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.branchRepository = branchRepository;
        this.branchStaffRepository = branchStaffRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.recipeRepository = recipeRepository;
        this.recipeIngredientRepository = recipeIngredientRepository;
        this.inventoryRepository = inventoryRepository;
        this.transactionService = transactionService;
        this.notificationService = notificationService;
    }

    // 1. Create customer order
    public OrderResponse createOrder(
            OrderRequest request, String customerEmail) {

        Branch branch = branchRepository.findById(request.getBranchId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Branch not found with ID: " + request.getBranchId()));

        if (!branch.isActive()) {
            throw new RuntimeException(
                    "Cannot place order at an inactive branch");
        }

        User customer = userRepository.findByEmail(customerEmail)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer not found"));

        if (!"CUSTOMER".equals(customer.getRole().getName())) {
            throw new RuntimeException(
                    "Only customers can place orders");
        }

        Order order = new Order();
        order.setBranch(branch);
        order.setCustomer(customer);
        order.setStatus(OrderStatus.PENDING);
        order.setTotalAmount(BigDecimal.ZERO);

        Order savedOrder = orderRepository.save(order);

        BigDecimal totalAmount = BigDecimal.ZERO;
        List<OrderItem> orderItems = new ArrayList<>();

        for (OrderItemRequest itemRequest : request.getItems()) {

            Product product = productRepository.findById(
                    itemRequest.getProductId()
            ).orElseThrow(() -> new ResourceNotFoundException(
                    "Product not found with ID: "
                            + itemRequest.getProductId()));

            if (!product.isAvailable()) {
                throw new RuntimeException(
                        "Product is unavailable: "
                                + product.getProductName());
            }

            BigDecimal unitPrice = product.getPrice();

            BigDecimal subtotal = unitPrice.multiply(
                    BigDecimal.valueOf(itemRequest.getQuantity()));

            OrderItem orderItem = new OrderItem();
            orderItem.setOrder(savedOrder);
            orderItem.setProduct(product);
            orderItem.setQuantity(itemRequest.getQuantity());
            orderItem.setUnitPrice(unitPrice);
            orderItem.setSubtotal(subtotal);

            orderItems.add(orderItem);
            totalAmount = totalAmount.add(subtotal);
        }

        orderItemRepository.saveAll(orderItems);

        savedOrder.setTotalAmount(totalAmount);

        Order finalOrder = orderRepository.save(savedOrder);

        // Notify active staff assigned to this branch after commit.
        Long orderId = finalOrder.getId();
        Long branchId = branch.getId();

        scheduleAfterCommit(() -> {

            List<String> staffEmails =
                    branchStaffRepository
                            .findByBranch_IdAndActiveTrue(branchId)
                            .stream()
                            .map(assignment ->
                                    assignment.getUser().getEmail())
                            .filter(email ->
                                    email != null && !email.isBlank())
                            .distinct()
                            .toList();

            notificationService.sendToUsers(
                    staffEmails,
                    "New Order Received",
                    "A new customer order #" + orderId
                            + " has been placed at "
                            + branch.getBranchName() + ".",
                    "ORDER_CREATED"
            );
        });

        return convertToResponse(finalOrder);
    }

    // 2. Get all orders
    @Transactional(readOnly = true)
    public List<OrderResponse> getAllOrders() {

        List<Order> orders = orderRepository.findAll();

        return convertOrdersToResponses(orders);
    }

    // 3. Get all orders with pagination and batch item fetching
    @Transactional(readOnly = true)
    public Page<OrderResponse> getAllOrders(Pageable pageable) {

        Page<Order> orders = orderRepository.findAll(pageable);

        List<OrderResponse> responses =
                convertOrdersToResponses(orders.getContent());

        return new PageImpl<>(
                responses,
                pageable,
                orders.getTotalElements());
    }

    // 4. Get order by ID with branch authorization
    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long id, String email) {

        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Order not found with ID: " + id));

        User user = getUserByEmail(email);

        verifyBranchAccess(user, order.getBranch().getId());

        return convertToResponse(order);
    }

    // 5. Get customer order history by customer ID
    @Transactional(readOnly = true)
    public List<OrderResponse> getCustomerOrders(Long customerId) {

        List<Order> orders =
                orderRepository.findByCustomer_Id(customerId);

        return convertOrdersToResponses(orders);
    }

    // 6. Get logged-in customer's order history
    @Transactional(readOnly = true)
    public List<OrderResponse> getCustomerOrdersByEmail(String email) {

        User customer = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer not found with email: " + email));

        List<Order> orders =
                orderRepository.findByCustomer_Id(customer.getId());

        return convertOrdersToResponses(orders);
    }

    // 7. Get branch orders with branch authorization
    @Transactional(readOnly = true)
    public List<OrderResponse> getBranchOrders(
            Long branchId, String email) {

        branchRepository.findById(branchId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Branch not found with ID: " + branchId));

        User user = getUserByEmail(email);

        verifyBranchAccess(user, branchId);

        List<Order> orders =
                orderRepository.findByBranch_Id(branchId);

        return convertOrdersToResponses(orders);
    }

    // 8. Update order status with order-level locking
    public OrderResponse updateOrderStatus(
            Long orderId,
            OrderStatus newStatus,
            String email) {

        // Lock the order row until this transaction completes.
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Order not found with ID: " + orderId));

        User user = getUserByEmail(email);

        verifyBranchAccess(user, order.getBranch().getId());

        OrderStatus currentStatus = order.getStatus();

        if (currentStatus == OrderStatus.COMPLETED
                || currentStatus == OrderStatus.CANCELLED) {

            throw new RuntimeException(
                    "Cannot update a completed or cancelled order");
        }

        if (newStatus == null) {
            throw new RuntimeException("Order status is required");
        }

        if (newStatus == OrderStatus.PENDING) {
            throw new RuntimeException(
                    "Cannot change an order back to PENDING");
        }

        if (newStatus == OrderStatus.CONFIRMED
                && currentStatus != OrderStatus.PENDING) {
            throw new RuntimeException("Invalid order status transition");
        }

        if (newStatus == OrderStatus.PREPARING
                && currentStatus != OrderStatus.CONFIRMED) {
            throw new RuntimeException("Invalid order status transition");
        }

        if (newStatus == OrderStatus.READY
                && currentStatus != OrderStatus.PREPARING) {
            throw new RuntimeException("Invalid order status transition");
        }

        if (newStatus == OrderStatus.COMPLETED
                && currentStatus != OrderStatus.READY) {
            throw new RuntimeException("Invalid order status transition");
        }

        if (newStatus == OrderStatus.CANCELLED
                && currentStatus != OrderStatus.PENDING
                && currentStatus != OrderStatus.CONFIRMED) {

            throw new RuntimeException(
                    "Only pending or confirmed orders can be cancelled");
        }

        // Automatically deduct ingredients when order is completed.
        if (newStatus == OrderStatus.COMPLETED) {
            deductIngredientsForOrder(order);
        }

        order.setStatus(newStatus);

        Order updatedOrder = orderRepository.save(order);

        // Notify the customer only after the transaction commits.
        String customerEmail = order.getCustomer().getEmail();
        Long updatedOrderId = order.getId();
        String statusName = newStatus.name();

        scheduleAfterCommit(() -> {

            notificationService.sendToUser(
                    customerEmail,
                    "Order Status Updated",
                    "Your order #" + updatedOrderId
                            + " status is now " + statusName + ".",
                    "ORDER_" + statusName
            );
        });

        return convertToResponse(updatedOrder);
    }

    // 9. Automatically deduct recipe ingredients with inventory locking
    private void deductIngredientsForOrder(Order order) {

        List<OrderItem> orderItems =
                orderItemRepository.findByOrder_Id(order.getId());

        for (OrderItem orderItem : orderItems) {

            Product product = orderItem.getProduct();

            Recipe recipe = recipeRepository.findByProduct_Id(product.getId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Recipe not found for product: "
                                    + product.getProductName()));

            List<RecipeIngredient> recipeIngredients =
                    recipeIngredientRepository.findByRecipe_Id(recipe.getId());

            if (recipeIngredients.isEmpty()) {
                throw new RuntimeException(
                        "Recipe has no ingredients for product: "
                                + product.getProductName());
            }

            for (RecipeIngredient recipeIngredient : recipeIngredients) {

                BigDecimal requiredQuantity =
                        recipeIngredient.getQuantity().multiply(
                                BigDecimal.valueOf(orderItem.getQuantity()));

                Long branchId = order.getBranch().getId();

                Long ingredientId =
                        recipeIngredient.getIngredient().getId();

                // Lock inventory before reading its current quantity.
                Inventory inventory = inventoryRepository
                        .findByBranchAndIngredientForUpdate(
                                branchId, ingredientId)
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Inventory not found for ingredient: "
                                        + recipeIngredient.getIngredient()
                                                .getIngredientName()));

                BigDecimal previousQuantity =
                        inventory.getAvailableQuantity();

                // Throw a dedicated exception for HTTP 409 handling.
                if (previousQuantity.compareTo(requiredQuantity) < 0) {

                    throw new InsufficientStockException(
                            "Insufficient stock for ingredient: "
                                    + recipeIngredient.getIngredient()
                                            .getIngredientName()
                                    + ". Required: " + requiredQuantity
                                    + ", Available: " + previousQuantity);
                }

                BigDecimal newQuantity =
                        previousQuantity.subtract(requiredQuantity);

                inventory.setAvailableQuantity(newQuantity);

                inventoryRepository.save(inventory);

                // Record automatic stock deduction.
                transactionService.recordTransaction(
                        order.getBranch(),
                        recipeIngredient.getIngredient(),
                        InventoryTransactionType.ORDER_DEDUCTION,
                        requiredQuantity,
                        previousQuantity,
                        newQuantity,
                        "Ingredients consumed for Order #" + order.getId());
            }
        }
    }

    // 10. Schedule notification after successful transaction commit
    private void scheduleAfterCommit(Runnable notificationTask) {

        if (TransactionSynchronizationManager
                .isSynchronizationActive()) {

            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {

                        @Override
                        public void afterCommit() {
                            notificationTask.run();
                        }
                    }
            );

        } else {
            notificationTask.run();
        }
    }

    // 11. Get user by email
    private User getUserByEmail(String email) {

        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found with email: " + email));
    }

    // 12. Verify branch access using active BranchStaff assignments
    private void verifyBranchAccess(User user, Long branchId) {

        String role = user.getRole().getName();

        // These roles can access all branches.
        if ("SUPER_ADMIN".equals(role)
                || "BUSINESS_ANALYST".equals(role)) {
            return;
        }

        // Branch managers and staff must have an active assignment.
        if ("BRANCH_MANAGER".equals(role)
                || "STAFF".equals(role)) {

            boolean hasActiveAssignment =
                    branchStaffRepository
                            .existsByBranch_IdAndUser_IdAndActiveTrue(
                                    branchId,
                                    user.getId());

            if (!hasActiveAssignment) {
                throw new AccessDeniedException(
                        "You are not actively assigned to this branch");
            }

            return;
        }

        throw new AccessDeniedException(
                "You are not authorized to access branch orders");
    }

    // 13. Convert one entity to response DTO
    private OrderResponse convertToResponse(Order order) {

        List<OrderItem> orderItems =
                orderItemRepository.findByOrder_Id(order.getId());

        return convertToResponse(order, orderItems);
    }

    // 14. Convert multiple orders using batch-fetched items
    private List<OrderResponse> convertOrdersToResponses(
            List<Order> orders) {

        if (orders.isEmpty()) {
            return List.of();
        }

        List<Long> orderIds = orders.stream()
                .map(Order::getId)
                .toList();

        Map<Long, List<OrderItem>> itemsByOrderId =
                orderItemRepository.findByOrder_IdIn(orderIds)
                        .stream()
                        .collect(Collectors.groupingBy(
                                item -> item.getOrder().getId()));

        return orders.stream()
                .map(order -> convertToResponse(
                        order,
                        itemsByOrderId.getOrDefault(
                                order.getId(), List.of())))
                .toList();
    }

    // 15. Convert order and its already-fetched items
    private OrderResponse convertToResponse(
            Order order,
            List<OrderItem> orderItems) {

        List<OrderResponse.OrderItemResponse> items =
                orderItems.stream()
                        .map(item ->
                                new OrderResponse.OrderItemResponse(
                                        item.getProduct().getId(),
                                        item.getProduct().getProductName(),
                                        item.getQuantity(),
                                        item.getUnitPrice(),
                                        item.getSubtotal()))
                        .toList();

        return new OrderResponse(
                order.getId(),
                order.getBranch().getId(),
                order.getBranch().getBranchName(),
                order.getCustomer().getId(),
                order.getCustomer().getName(),
                order.getTotalAmount(),
                order.getStatus().name(),
                items,
                order.getCreatedAt());
    }
}
