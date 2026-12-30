
package com.brewops.backend.service;

import com.brewops.backend.entity.Branch;
import com.brewops.backend.entity.Order;
import com.brewops.backend.entity.OrderStatus;
import com.brewops.backend.entity.User;
import com.brewops.backend.repository.BranchRepository;
import com.brewops.backend.repository.BranchStaffRepository;
import com.brewops.backend.repository.InventoryRepository;
import com.brewops.backend.repository.OrderItemRepository;
import com.brewops.backend.repository.OrderRepository;
import com.brewops.backend.repository.ProductRepository;
import com.brewops.backend.repository.RecipeIngredientRepository;
import com.brewops.backend.repository.RecipeRepository;
import com.brewops.backend.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class OrderServiceIsolationTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderItemRepository orderItemRepository;

    @Mock
    private BranchRepository branchRepository;

    @Mock
    private BranchStaffRepository branchStaffRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private RecipeRepository recipeRepository;

    @Mock
    private RecipeIngredientRepository recipeIngredientRepository;

    @Mock
    private InventoryRepository inventoryRepository;

    @Mock
    private InventoryTransactionService inventoryTransactionService;

    @InjectMocks
    private OrderService orderService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void customerShouldOnlyReceiveTheirOwnOrders() {

        // Arrange: authenticated customer
        User customer = mock(User.class);
        when(customer.getId()).thenReturn(9L);
        when(customer.getName()).thenReturn("Rollback Test Customer");

        when(userRepository.findByEmail("rollback.customer@example.com"))
                .thenReturn(Optional.of(customer));

        // Arrange: customer's order
        Branch branch = mock(Branch.class);
        when(branch.getId()).thenReturn(1L);
        when(branch.getBranchName()).thenReturn("T Nagar");

        Order customerOrder = mock(Order.class);
        when(customerOrder.getId()).thenReturn(5L);
        when(customerOrder.getBranch()).thenReturn(branch);
        when(customerOrder.getCustomer()).thenReturn(customer);
        when(customerOrder.getTotalAmount()).thenReturn(
                BigDecimal.valueOf(200000)
        );
        when(customerOrder.getStatus()).thenReturn(OrderStatus.READY);
        when(customerOrder.getCreatedAt()).thenReturn(LocalDateTime.now());

        when(orderRepository.findByCustomer_Id(9L))
                .thenReturn(List.of(customerOrder));

        when(orderItemRepository.findByOrder_IdIn(List.of(5L)))
                .thenReturn(List.of());

        // Act
        var result = orderService.getCustomerOrdersByEmail(
                "rollback.customer@example.com"
        );

        // Assert
        assertEquals(1, result.size());

        // Verify that the authenticated customer's ID was used
        verify(orderRepository).findByCustomer_Id(9L);

        // Verify that another customer's orders were not requested
        verify(orderRepository, never()).findByCustomer_Id(6L);
    }
}
