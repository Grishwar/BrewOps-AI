
package com.brewops.backend.service;

import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.brewops.backend.dto.LowStockDashboardResponse;
import com.brewops.backend.entity.Inventory;
import com.brewops.backend.entity.User;
import com.brewops.backend.repository.BranchStaffRepository;
import com.brewops.backend.repository.LowStockDashboardRepository;
import com.brewops.backend.repository.UserRepository;

@Service
@Transactional(readOnly = true)
public class LowStockDashboardService {

    private final LowStockDashboardRepository repository;
    private final BranchStaffRepository branchStaffRepository;
    private final UserRepository userRepository;

    public LowStockDashboardService(
            LowStockDashboardRepository repository,
            BranchStaffRepository branchStaffRepository,
            UserRepository userRepository) {

        this.repository = repository;
        this.branchStaffRepository = branchStaffRepository;
        this.userRepository = userRepository;
    }

    public List<LowStockDashboardResponse> getLowStockItems() {

        List<Inventory> inventories;

        if (hasGlobalAccess()) {

            inventories = repository.findLowStockItems();

        } else if (hasRole("BRANCH_MANAGER")) {

            Long userId = getCurrentUserId();

            List<Long> branchIds = branchStaffRepository
                    .findByUser_IdAndActiveTrue(userId)
                    .stream()
                    .map(assignment -> assignment.getBranch().getId())
                    .distinct()
                    .toList();

            inventories = branchIds.isEmpty()
                    ? List.of()
                    : repository.findByBranch_IdIn(branchIds);

            // Keep only low-stock records
            inventories = inventories.stream()
                    .filter(inventory ->
                            inventory.getAvailableQuantity()
                                    .compareTo(
                                            inventory.getMinimumStockLevel()
                                    ) <= 0)
                    .toList();

        } else {

            throw new AccessDeniedException(
                    "Low-stock dashboard access denied");
        }

        return inventories.stream()
                .map(inventory -> new LowStockDashboardResponse(
                        inventory.getId(),
                        inventory.getBranch().getId(),
                        inventory.getBranch().getBranchName(),
                        inventory.getIngredient().getId(),
                        inventory.getIngredient().getIngredientName(),
                        inventory.getIngredient().getUnit(),
                        inventory.getAvailableQuantity(),
                        inventory.getMinimumStockLevel(),
                        inventory.getAvailableQuantity()
                                .compareTo(
                                        inventory.getMinimumStockLevel()
                                ) <= 0
                ))
                .toList();
    }

    private boolean hasGlobalAccess() {
        return hasRole("SUPER_ADMIN")
                || hasRole("BUSINESS_ANALYST");
    }

    private boolean hasRole(String role) {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        return authentication != null
                && authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_" + role));
    }

    private Long getCurrentUserId() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Authentication required");
        }

        User user = userRepository
                .findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() ->
                        new AccessDeniedException("User not found"));

        return user.getId();
    }
}
