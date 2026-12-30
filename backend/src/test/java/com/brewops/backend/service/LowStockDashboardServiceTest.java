
package com.brewops.backend.service;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.MockitoAnnotations;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import com.brewops.backend.entity.Branch;
import com.brewops.backend.entity.BranchStaff;
import com.brewops.backend.entity.User;
import com.brewops.backend.repository.BranchStaffRepository;
import com.brewops.backend.repository.LowStockDashboardRepository;
import com.brewops.backend.repository.UserRepository;

class LowStockDashboardServiceTest {

    @Mock
    private LowStockDashboardRepository repository;

    @Mock
    private BranchStaffRepository branchStaffRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private LowStockDashboardService dashboardService;

    private AutoCloseable mocks;

    @BeforeEach
    void setUp() {
        mocks = MockitoAnnotations.openMocks(this);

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

        when(userRepository.findByEmailIgnoreCase(
                "manager@brewops.com"))
                .thenReturn(Optional.of(manager));

        Branch branch = mock(Branch.class);
        when(branch.getId()).thenReturn(1L);

        BranchStaff assignment = mock(BranchStaff.class);
        when(assignment.getBranch()).thenReturn(branch);

        when(branchStaffRepository.findByUser_IdAndActiveTrue(3L))
                .thenReturn(List.of(assignment));

        // Only the manager's assigned branch is returned.
        when(repository.findByBranch_IdIn(List.of(1L)))
                .thenReturn(List.of());
    }

    @AfterEach
    void tearDown() throws Exception {
        SecurityContextHolder.clearContext();
        mocks.close();
    }

    @Test
    void branchManagerShouldOnlyQueryAssignedBranches() {

        var result = dashboardService.getLowStockItems();

        assertEquals(0, result.size());

        verify(repository).findByBranch_IdIn(List.of(1L));

        verify(repository, never()).findLowStockItems();
    }
}
