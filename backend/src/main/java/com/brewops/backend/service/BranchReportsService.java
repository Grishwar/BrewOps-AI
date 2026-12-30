
package com.brewops.backend.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.brewops.backend.dto.RevenueDateRangeResponse;
import com.brewops.backend.entity.Branch;
import com.brewops.backend.entity.User;
import com.brewops.backend.repository.BranchRepository;
import com.brewops.backend.repository.BranchStaffRepository;
import com.brewops.backend.repository.DashboardRepository;
import com.brewops.backend.repository.UserRepository;

@Service
@Transactional(readOnly = true)
public class BranchReportsService {

    private final BranchRepository branchRepository;
    private final BranchStaffRepository branchStaffRepository;
    private final DashboardRepository dashboardRepository;
    private final UserRepository userRepository;

    public BranchReportsService(
            BranchRepository branchRepository,
            BranchStaffRepository branchStaffRepository,
            DashboardRepository dashboardRepository,
            UserRepository userRepository) {

        this.branchRepository = branchRepository;
        this.branchStaffRepository = branchStaffRepository;
        this.dashboardRepository = dashboardRepository;
        this.userRepository = userRepository;
    }

    public RevenueDateRangeResponse getBranchRevenueReport(
            Long branchId,
            String email,
            LocalDate startDate,
            LocalDate endDate) {

        if (branchId == null || branchId <= 0) {
            throw new IllegalArgumentException("Invalid branch ID");
        }

        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException(
                    "Start date and end date are required");
        }

        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException(
                    "End date cannot be before start date");
        }

        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() ->
                        new AccessDeniedException("User not found"));

        if (!user.isActive()) {
            throw new AccessDeniedException("User account is inactive");
        }

        String role = user.getRole().getName();

        if (!role.equals("BRANCH_MANAGER")) {
            throw new AccessDeniedException(
                    "Only branch managers can generate branch revenue reports");
        }

        Branch branch = branchRepository.findById(branchId)
                .orElseThrow(() ->
                        new AccessDeniedException("Branch not found"));

        if (!branch.isActive()) {
            throw new AccessDeniedException("Branch is inactive");
        }

        boolean hasAccess = branchStaffRepository
                .findByUser_IdAndActiveTrue(user.getId())
                .stream()
                .anyMatch(assignment ->
                        assignment.getBranch().getId().equals(branchId)
                        && assignment.getBranch().isActive());

        if (!hasAccess) {
            throw new AccessDeniedException(
                    "You are not assigned to this branch");
        }

        LocalDateTime startDateTime = startDate.atStartOfDay();
        LocalDateTime endDateTime =
                endDate.plusDays(1).atStartOfDay();

        BigDecimal revenue =
                dashboardRepository.calculateRevenueByBranchBetweenDates(
                        branchId,
                        startDateTime,
                        endDateTime
                );

        return new RevenueDateRangeResponse(
                startDate,
                endDate,
                revenue == null ? BigDecimal.ZERO : revenue
        );
    }
}
