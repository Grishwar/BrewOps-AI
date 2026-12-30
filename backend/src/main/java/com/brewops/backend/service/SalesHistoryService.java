
package com.brewops.backend.service;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.brewops.backend.dto.DailySalesResponse;
import com.brewops.backend.entity.Branch;
import com.brewops.backend.entity.User;
import com.brewops.backend.exception.ResourceNotFoundException;
import com.brewops.backend.repository.BranchRepository;
import com.brewops.backend.repository.BranchStaffRepository;
import com.brewops.backend.repository.OrderRepository;
import com.brewops.backend.repository.UserRepository;

@Service
@Transactional(readOnly = true)
public class SalesHistoryService {

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final BranchRepository branchRepository;
    private final BranchStaffRepository branchStaffRepository;

    public SalesHistoryService(
            OrderRepository orderRepository,
            UserRepository userRepository,
            BranchRepository branchRepository,
            BranchStaffRepository branchStaffRepository) {

        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.branchRepository = branchRepository;
        this.branchStaffRepository = branchStaffRepository;
    }

    // Global sales history for SUPER_ADMIN and BUSINESS_ANALYST
    public List<DailySalesResponse> getGlobalDailySales(
            String email,
            LocalDateTime startDate) {

        User user = getActiveUser(email);
        String role = user.getRole().getName();

        if (!"SUPER_ADMIN".equals(role)
                && !"BUSINESS_ANALYST".equals(role)) {
            throw new AccessDeniedException(
                    "You are not authorized to access global sales data");
        }

        return convertResults(
                orderRepository.findDailyCompletedSales(startDate));
    }

    // Branch-specific sales history with role-based access
    public List<DailySalesResponse> getBranchDailySales(
            String email,
            Long branchId,
            LocalDateTime startDate) {

        User user = getActiveUser(email);
        String role = user.getRole().getName();

        Branch branch = branchRepository.findById(branchId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Branch not found"));

        if (!branch.isActive()) {
            throw new AccessDeniedException(
                    "This branch is inactive");
        }

        // SUPER_ADMIN and BUSINESS_ANALYST can access all branches.
        if ("SUPER_ADMIN".equals(role)
                || "BUSINESS_ANALYST".equals(role)) {

            return convertResults(
                    orderRepository.findDailyCompletedSalesByBranch(
                            branchId, startDate));
        }

        // BRANCH_MANAGER and STAFF can access assigned branches only.
        if ("BRANCH_MANAGER".equals(role)
                || "STAFF".equals(role)) {

            boolean assigned = branchStaffRepository
                    .existsByBranch_IdAndUser_IdAndActiveTrue(
                            branchId, user.getId());

            if (!assigned) {
                throw new AccessDeniedException(
                        "You are not assigned to this branch");
            }

            return convertResults(
                    orderRepository.findDailyCompletedSalesByBranch(
                            branchId, startDate));
        }

        throw new AccessDeniedException(
                "You are not authorized to access branch sales data");
    }

    private User getActiveUser(String email) {

        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        if (!user.isActive() || user.getRole() == null) {
            throw new AccessDeniedException(
                    "User account is inactive or has no role");
        }

        return user;
    }

    private List<DailySalesResponse> convertResults(
            List<Object[]> results) {

        return results.stream()
                .map(row -> {
                    LocalDate date = row[0] instanceof Date sqlDate
                            ? sqlDate.toLocalDate()
                            : (LocalDate) row[0];

                    BigDecimal revenue =
                            new BigDecimal(row[1].toString());

                    return new DailySalesResponse(date, revenue);
                })
                .toList();
    }
}
