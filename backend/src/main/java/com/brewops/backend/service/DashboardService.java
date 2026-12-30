
package com.brewops.backend.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import com.brewops.backend.dto.DashboardSummaryResponse;
import com.brewops.backend.dto.RevenueDateRangeResponse;
import com.brewops.backend.entity.Branch;
import com.brewops.backend.entity.BranchStaff;
import com.brewops.backend.entity.User;
import com.brewops.backend.repository.BranchRepository;
import com.brewops.backend.repository.BranchStaffRepository;
import com.brewops.backend.repository.DashboardRepository;
import com.brewops.backend.repository.ProductRepository;
import com.brewops.backend.repository.UserRepository;

@Service
public class DashboardService {

    private final BranchRepository branchRepository;
    private final BranchStaffRepository branchStaffRepository;
    private final DashboardRepository dashboardRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;

    public DashboardService(
            BranchRepository branchRepository,
            BranchStaffRepository branchStaffRepository,
            DashboardRepository dashboardRepository,
            UserRepository userRepository,
            ProductRepository productRepository) {

        this.branchRepository = branchRepository;
        this.branchStaffRepository = branchStaffRepository;
        this.dashboardRepository = dashboardRepository;
        this.userRepository = userRepository;
        this.productRepository = productRepository;
    }

    // GLOBAL DASHBOARD - SUPER_ADMIN and BUSINESS_ANALYST

    public DashboardSummaryResponse getDashboardSummary() {

        long totalBranches = branchRepository.count();
        long activeBranches = branchRepository.countByActiveTrue();

        long totalOrders = dashboardRepository.countTotalOrders();
        long completedOrders = dashboardRepository.countCompletedOrders();
        long pendingOrders = dashboardRepository.countPendingOrders();

        BigDecimal totalRevenue =
                dashboardRepository.calculateTotalRevenue();

        if (totalRevenue == null) {
            totalRevenue = BigDecimal.ZERO;
        }

        long activeStaff =
                userRepository.countByActiveTrueAndRole_NameIn(
                        List.of("STAFF", "BRANCH_MANAGER")
                );

        long availableProducts =
                productRepository.countByAvailableTrue();

        BigDecimal growthRate = calculateMonthlyGrowth();

        return new DashboardSummaryResponse(
                totalBranches,
                activeBranches,
                totalOrders,
                completedOrders,
                pendingOrders,
                totalRevenue,
                activeStaff,
                availableProducts,
                growthRate
        );
    }

    // BRANCH DASHBOARD - BRANCH_MANAGER and STAFF

    public DashboardSummaryResponse getBranchDashboardSummary(
            Long branchId,
            String email) {

        if (branchId == null || branchId <= 0) {
            throw new IllegalArgumentException("Invalid branch ID");
        }

        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() ->
                        new AccessDeniedException("User not found"));

        if (!user.isActive()) {
            throw new AccessDeniedException(
                    "User account is inactive");
        }

        String role = user.getRole().getName();

        if (!role.equals("BRANCH_MANAGER") && !role.equals("STAFF")) {
            throw new AccessDeniedException(
                    "You are not authorized to access branch dashboard");
        }

        Branch branch = branchRepository.findById(branchId)
                .orElseThrow(() ->
                        new AccessDeniedException("Branch not found"));

        if (!branch.isActive()) {
            throw new AccessDeniedException(
                    "This branch is inactive");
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

        long totalOrders =
                dashboardRepository.countTotalOrdersByBranch(branchId);

        long completedOrders =
                dashboardRepository.countCompletedOrdersByBranch(branchId);

        long pendingOrders =
                dashboardRepository.countPendingOrdersByBranch(branchId);

        BigDecimal totalRevenue =
                dashboardRepository.calculateTotalRevenueByBranch(branchId);

        if (totalRevenue == null) {
            totalRevenue = BigDecimal.ZERO;
        }

        long activeStaff = branchStaffRepository
                .findByBranch_IdAndActiveTrue(branchId)
                .stream()
                .filter(assignment -> assignment.getUser().isActive())
                .filter(assignment -> {
                    String staffRole =
                            assignment.getUser().getRole().getName();

                    return staffRole.equals("STAFF")
                            || staffRole.equals("BRANCH_MANAGER");
                })
                .map(BranchStaff::getUser)
                .map(User::getId)
                .distinct()
                .count();

        YearMonth currentMonth = YearMonth.now();
        YearMonth previousMonth = currentMonth.minusMonths(1);

        BigDecimal currentRevenue =
                calculateBranchMonthlyRevenue(branchId, currentMonth);

        BigDecimal previousRevenue =
                calculateBranchMonthlyRevenue(branchId, previousMonth);

        BigDecimal growthRate =
                calculateGrowth(currentRevenue, previousRevenue);

        long activeBranchCount = branch.isActive() ? 1 : 0;

        long availableProducts =
                productRepository.countByAvailableTrue();

        return new DashboardSummaryResponse(
                1,
                activeBranchCount,
                totalOrders,
                completedOrders,
                pendingOrders,
                totalRevenue,
                activeStaff,
                availableProducts,
                growthRate
        );
    }

    // GLOBAL MONTHLY GROWTH

    private BigDecimal calculateMonthlyGrowth() {

        YearMonth currentMonth = YearMonth.now();
        YearMonth previousMonth = currentMonth.minusMonths(1);

        BigDecimal currentRevenue =
                calculateMonthlyRevenue(currentMonth);

        BigDecimal previousRevenue =
                calculateMonthlyRevenue(previousMonth);

        return calculateGrowth(currentRevenue, previousRevenue);
    }

    private BigDecimal calculateMonthlyRevenue(YearMonth month) {

        LocalDateTime startDate =
                month.atDay(1).atStartOfDay();

        LocalDateTime endDate =
                month.plusMonths(1).atDay(1).atStartOfDay();

        BigDecimal revenue =
                dashboardRepository.calculateRevenueBetweenDates(
                        startDate,
                        endDate
                );

        return revenue == null ? BigDecimal.ZERO : revenue;
    }

    // BRANCH MONTHLY REVENUE

    private BigDecimal calculateBranchMonthlyRevenue(
            Long branchId,
            YearMonth month) {

        LocalDateTime startDate =
                month.atDay(1).atStartOfDay();

        LocalDateTime endDate =
                month.plusMonths(1).atDay(1).atStartOfDay();

        BigDecimal revenue =
                dashboardRepository.calculateRevenueByBranchBetweenDates(
                        branchId,
                        startDate,
                        endDate
                );

        return revenue == null ? BigDecimal.ZERO : revenue;
    }

    // COMMON GROWTH CALCULATION

    private BigDecimal calculateGrowth(
            BigDecimal currentRevenue,
            BigDecimal previousRevenue) {

        if (previousRevenue.compareTo(BigDecimal.ZERO) == 0) {
            return null;
        }

        return currentRevenue
                .subtract(previousRevenue)
                .multiply(BigDecimal.valueOf(100))
                .divide(previousRevenue, 2, RoundingMode.HALF_UP);
    }

    // GLOBAL REVENUE DATE RANGE

    public RevenueDateRangeResponse getRevenueBetweenDates(
            LocalDate startDate,
            LocalDate endDate) {

        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException(
                    "Start date and end date are required"
            );
        }

        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException(
                    "End date cannot be before start date"
            );
        }

        LocalDateTime startDateTime =
                startDate.atStartOfDay();

        LocalDateTime endDateTime =
                endDate.plusDays(1).atStartOfDay();

        BigDecimal revenue =
                dashboardRepository.calculateRevenueBetweenDates(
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
