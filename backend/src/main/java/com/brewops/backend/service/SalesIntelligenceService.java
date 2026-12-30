
package com.brewops.backend.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import com.brewops.backend.dto.DailySalesAnalyticsResponse;
import com.brewops.backend.dto.HourlySalesResponse;
import com.brewops.backend.dto.ProductSalesResponse;
import com.brewops.backend.entity.Branch;
import com.brewops.backend.entity.User;
import com.brewops.backend.repository.BranchRepository;
import com.brewops.backend.repository.BranchStaffRepository;
import com.brewops.backend.repository.SalesIntelligenceRepository;
import com.brewops.backend.repository.UserRepository;

@Service
public class SalesIntelligenceService {

    private final SalesIntelligenceRepository salesRepository;
    private final UserRepository userRepository;
    private final BranchRepository branchRepository;
    private final BranchStaffRepository branchStaffRepository;

    public SalesIntelligenceService(
            SalesIntelligenceRepository salesRepository,
            UserRepository userRepository,
            BranchRepository branchRepository,
            BranchStaffRepository branchStaffRepository) {

        this.salesRepository = salesRepository;
        this.userRepository = userRepository;
        this.branchRepository = branchRepository;
        this.branchStaffRepository = branchStaffRepository;
    }

    public List<DailySalesAnalyticsResponse> getGlobalDailySales(
            LocalDate startDate, LocalDate endDate, String email) {

        validateGlobalAccess(email);
        validateDates(startDate, endDate);

        return salesRepository.findGlobalDailySales(
                startDate.atStartOfDay(),
                endDate.plusDays(1).atStartOfDay()
        ).stream().map(this::mapDailySales).toList();
    }

    public List<DailySalesAnalyticsResponse> getBranchDailySales(
            Long branchId, LocalDate startDate,
            LocalDate endDate, String email) {

        validateBranchAccess(branchId, email);
        validateDates(startDate, endDate);

        return salesRepository.findBranchDailySales(
                branchId,
                startDate.atStartOfDay(),
                endDate.plusDays(1).atStartOfDay()
        ).stream().map(this::mapDailySales).toList();
    }

    public List<ProductSalesResponse> getGlobalProductSales(
            LocalDate startDate, LocalDate endDate, String email) {

        validateGlobalAccess(email);
        validateDates(startDate, endDate);

        return salesRepository.findGlobalProductSales(
                startDate.atStartOfDay(),
                endDate.plusDays(1).atStartOfDay()
        ).stream().map(this::mapProductSales).toList();
    }

    public List<ProductSalesResponse> getBranchProductSales(
            Long branchId, LocalDate startDate,
            LocalDate endDate, String email) {

        validateBranchAccess(branchId, email);
        validateDates(startDate, endDate);

        return salesRepository.findBranchProductSales(
                branchId,
                startDate.atStartOfDay(),
                endDate.plusDays(1).atStartOfDay()
        ).stream().map(this::mapProductSales).toList();
    }

    public List<HourlySalesResponse> getGlobalHourlySales(
            LocalDate startDate, LocalDate endDate, String email) {

        validateGlobalAccess(email);
        validateDates(startDate, endDate);

        return salesRepository.findGlobalHourlySales(
                startDate.atStartOfDay(),
                endDate.plusDays(1).atStartOfDay()
        ).stream().map(this::mapHourlySales).toList();
    }

    public List<HourlySalesResponse> getBranchHourlySales(
            Long branchId, LocalDate startDate,
            LocalDate endDate, String email) {

        validateBranchAccess(branchId, email);
        validateDates(startDate, endDate);

        return salesRepository.findBranchHourlySales(
                branchId,
                startDate.atStartOfDay(),
                endDate.plusDays(1).atStartOfDay()
        ).stream().map(this::mapHourlySales).toList();
    }

    private void validateGlobalAccess(String email) {

        User user = getActiveUser(email);
        String role = user.getRole().getName();

        if (!role.equals("SUPER_ADMIN")
                && !role.equals("BUSINESS_ANALYST")) {
            throw new AccessDeniedException(
                    "Not authorized to access global sales intelligence"
            );
        }
    }

    private void validateBranchAccess(Long branchId, String email) {

        if (branchId == null || branchId <= 0) {
            throw new IllegalArgumentException("Invalid branch ID");
        }

        User user = getActiveUser(email);
        String role = user.getRole().getName();

        if (role.equals("SUPER_ADMIN")
                || role.equals("BUSINESS_ANALYST")) {
            validateActiveBranch(branchId);
            return;
        }

        if (!role.equals("BRANCH_MANAGER") && !role.equals("STAFF")) {
            throw new AccessDeniedException(
                    "Not authorized to access branch sales intelligence"
            );
        }

        validateActiveBranch(branchId);

        boolean hasAccess = branchStaffRepository
                .findByUser_IdAndActiveTrue(user.getId())
                .stream()
                .anyMatch(assignment ->
                        assignment.getBranch().getId().equals(branchId)
                        && assignment.getBranch().isActive());

        if (!hasAccess) {
            throw new AccessDeniedException(
                    "You are not assigned to this branch"
            );
        }
    }

    private User getActiveUser(String email) {

        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() ->
                        new AccessDeniedException("User not found"));

        if (!user.isActive()) {
            throw new AccessDeniedException("User account is inactive");
        }

        return user;
    }

    private void validateActiveBranch(Long branchId) {

        Branch branch = branchRepository.findById(branchId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Branch not found"));

        if (!branch.isActive()) {
            throw new AccessDeniedException("This branch is inactive");
        }
    }

    private void validateDates(
            LocalDate startDate, LocalDate endDate) {

        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException(
                    "Start date and end date are required");
        }

        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException(
                    "End date cannot be before start date");
        }

        if (startDate.isBefore(LocalDate.now().minusYears(2))) {
            throw new IllegalArgumentException(
                    "Date range cannot exceed two years");
        }
    }

    private DailySalesAnalyticsResponse mapDailySales(Object[] row) {

        return new DailySalesAnalyticsResponse(
                (LocalDate) row[0],
                ((Number) row[1]).longValue(),
                (BigDecimal) row[2]
        );
    }

    private ProductSalesResponse mapProductSales(Object[] row) {

        return new ProductSalesResponse(
                ((Number) row[0]).longValue(),
                (String) row[1],
                ((Number) row[2]).longValue(),
                (BigDecimal) row[3]
        );
    }

    private HourlySalesResponse mapHourlySales(Object[] row) {

        return new HourlySalesResponse(
                ((Number) row[0]).intValue(),
                ((Number) row[1]).longValue(),
                (BigDecimal) row[2]
        );
    }
}
