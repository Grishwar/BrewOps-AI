
package com.brewops.backend.service;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.MockitoAnnotations;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import com.brewops.backend.entity.User;
import com.brewops.backend.repository.BranchRepository;
import com.brewops.backend.repository.BranchStaffRepository;
import com.brewops.backend.repository.InventoryTransactionRepository;
import com.brewops.backend.repository.UserRepository;

class InventoryTransactionServiceTest {

    @Mock
    private InventoryTransactionRepository transactionRepository;

    @Mock
    private BranchStaffRepository branchStaffRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private BranchRepository branchRepository;

    @InjectMocks
    private InventoryTransactionService transactionService;

    private AutoCloseable mocks;

    @BeforeEach
    void setUp() {
        mocks = MockitoAnnotations.openMocks(this);

        // Simulate authenticated T Nagar Branch Manager
        var authentication =
                new UsernamePasswordAuthenticationToken(
                        "manager@brewops.com",
                        "N/A",
                        List.of(new SimpleGrantedAuthority(
                                "ROLE_BRANCH_MANAGER"))
                );

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);

        User manager = mock(User.class);
        when(manager.getId()).thenReturn(3L);

        when(userRepository.findByEmail("manager@brewops.com"))
                .thenReturn(Optional.of(manager));

        when(branchRepository.existsById(2L))
                .thenReturn(true);

        // Manager ID 3 is NOT assigned to Velachery branch ID 2
        when(branchStaffRepository
                .existsByBranch_IdAndUser_IdAndActiveTrue(2L, 3L))
                .thenReturn(false);
    }

    @AfterEach
    void tearDown() throws Exception {
        SecurityContextHolder.clearContext();
        mocks.close();
    }

    @Test
    void branchManagerCannotAccessAnotherBranchTransactions() {

        assertThrows(
                AccessDeniedException.class,
                () -> transactionService.getTransactionsByBranch(2L)
        );

        // Verify that unauthorized transaction data was never fetched
        verify(transactionRepository, never())
                .findByBranch_Id(2L);
    }
}
