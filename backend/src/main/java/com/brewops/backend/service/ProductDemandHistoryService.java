package com.brewops.backend.service;

import java.sql.Date;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.brewops.backend.dto.DailyProductDemandResponse;
import com.brewops.backend.dto.ProductDemandCoverageResponse;
import com.brewops.backend.entity.Branch;
import com.brewops.backend.entity.User;
import com.brewops.backend.repository.BranchRepository;
import com.brewops.backend.repository.BranchStaffRepository;
import com.brewops.backend.repository.ProductDemandHistoryRepository;
import com.brewops.backend.repository.UserRepository;

@Service
@Transactional(readOnly = true)
public class ProductDemandHistoryService {

    private static final int MINIMUM_REQUIRED_DAYS = 14;

    private final ProductDemandHistoryRepository demandRepository;
    private final UserRepository userRepository;
    private final BranchRepository branchRepository;
    private final BranchStaffRepository branchStaffRepository;

    public ProductDemandHistoryService(
            ProductDemandHistoryRepository demandRepository,
            UserRepository userRepository,
            BranchRepository branchRepository,
            BranchStaffRepository branchStaffRepository) {

        this.demandRepository = demandRepository;
        this.userRepository = userRepository;
        this.branchRepository = branchRepository;
        this.branchStaffRepository = branchStaffRepository;
    }

    // Retrieve global daily product demand.
    public List<DailyProductDemandResponse> getGlobalDailyDemand(
            int historyDays,
            String email) {

        validateHistoryDays(historyDays);
        validateGlobalAccess(email);

        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusDays(historyDays - 1L);

        return demandRepository.findGlobalDailyProductDemand(
                startDate.atStartOfDay(),
                endDate.plusDays(1).atStartOfDay()
        ).stream()
                .map(this::mapDemand)
                .toList();
    }

    // Retrieve daily product demand for one branch.
    public List<DailyProductDemandResponse> getBranchDailyDemand(
            Long branchId,
            int historyDays,
            String email) {

        validateHistoryDays(historyDays);
        validateBranchAccess(branchId, email);

        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusDays(historyDays - 1L);

        return demandRepository.findBranchDailyProductDemand(
                branchId,
                startDate.atStartOfDay(),
                endDate.plusDays(1).atStartOfDay()
        ).stream()
                .map(this::mapDemand)
                .toList();
    }

    // Retrieve historical coverage across all authorized branches.
    public List<ProductDemandCoverageResponse> getGlobalDemandCoverage(
            int historyDays,
            String email) {

        List<DailyProductDemandResponse> dailyRecords =
                getGlobalDailyDemand(historyDays, email);

        return calculateCoverage(dailyRecords);
    }

    // Retrieve historical coverage for one authorized branch.
    public List<ProductDemandCoverageResponse> getBranchDemandCoverage(
            Long branchId,
            int historyDays,
            String email) {

        List<DailyProductDemandResponse> dailyRecords =
                getBranchDailyDemand(branchId, historyDays, email);

        return calculateCoverage(dailyRecords);
    }

    // Aggregate daily records into branch/product coverage.
    private List<ProductDemandCoverageResponse> calculateCoverage(
            List<DailyProductDemandResponse> dailyRecords) {

        Map<DemandKey, CoverageAccumulator> groupedData =
                new LinkedHashMap<>();

        for (DailyProductDemandResponse record : dailyRecords) {

            DemandKey key = new DemandKey(
                    record.getBranchId(),
                    record.getProductId()
            );

            CoverageAccumulator accumulator =
                    groupedData.computeIfAbsent(
                            key,
                            ignored -> new CoverageAccumulator(record)
                    );

            accumulator.add(record);
        }

        return groupedData.values().stream()
                .map(this::mapCoverage)
                .toList();
    }

    private ProductDemandCoverageResponse mapCoverage(
            CoverageAccumulator accumulator) {

        long recordedDays = accumulator.recordedDays;

        return new ProductDemandCoverageResponse(
                accumulator.branchId,
                accumulator.branchName,
                accumulator.productId,
                accumulator.productName,
                recordedDays,
                accumulator.totalQuantitySold,
                accumulator.firstRecordedDate,
                accumulator.latestRecordedDate,
                MINIMUM_REQUIRED_DAYS,
                recordedDays >= MINIMUM_REQUIRED_DAYS
        );
    }

    private void validateHistoryDays(int historyDays) {

        if (historyDays < 1 || historyDays > 365) {
            throw new IllegalArgumentException(
                    "History days must be between 1 and 365"
            );
        }
    }

    private void validateGlobalAccess(String email) {

        User user = getActiveUser(email);
        String role = user.getRole().getName();

        if (!role.equals("SUPER_ADMIN")
                && !role.equals("BUSINESS_ANALYST")) {

            throw new AccessDeniedException(
                    "Not authorized to access global product demand"
            );
        }
    }

    private void validateBranchAccess(
            Long branchId,
            String email) {

        if (branchId == null || branchId <= 0) {
            throw new IllegalArgumentException("Invalid branch ID");
        }

        User user = getActiveUser(email);
        String role = user.getRole().getName();

        validateActiveBranch(branchId);

        if (role.equals("SUPER_ADMIN")
                || role.equals("BUSINESS_ANALYST")) {
            return;
        }

        if (!role.equals("BRANCH_MANAGER")
                && !role.equals("STAFF")) {

            throw new AccessDeniedException(
                    "Not authorized to access branch product demand"
            );
        }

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
            throw new AccessDeniedException(
                    "User account is inactive"
            );
        }

        return user;
    }

    private void validateActiveBranch(Long branchId) {

        Branch branch = branchRepository.findById(branchId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Branch not found"));

        if (!branch.isActive()) {
            throw new AccessDeniedException(
                    "This branch is inactive"
            );
        }
    }

    private DailyProductDemandResponse mapDemand(Object[] row) {

        return new DailyProductDemandResponse(
                ((Number) row[0]).longValue(),
                (String) row[1],
                ((Number) row[2]).longValue(),
                (String) row[3],
                convertToLocalDate(row[4]),
                ((Number) row[5]).longValue()
        );
    }

    private LocalDate convertToLocalDate(Object value) {

        if (value instanceof LocalDate date) {
            return date;
        }

        if (value instanceof Date date) {
            return date.toLocalDate();
        }

        throw new IllegalStateException(
                "Unexpected demand date type: "
                        + (value == null
                                ? "null"
                                : value.getClass().getName())
        );
    }

    private record DemandKey(
            Long branchId,
            Long productId) {
    }

    private static class CoverageAccumulator {

        private final Long branchId;
        private final String branchName;
        private final Long productId;
        private final String productName;

        private long recordedDays;
        private long totalQuantitySold;

        private LocalDate firstRecordedDate;
        private LocalDate latestRecordedDate;

        private CoverageAccumulator(
                DailyProductDemandResponse firstRecord) {

            this.branchId = firstRecord.getBranchId();
            this.branchName = firstRecord.getBranchName();
            this.productId = firstRecord.getProductId();
            this.productName = firstRecord.getProductName();
        }

        private void add(DailyProductDemandResponse record) {

            recordedDays++;
            totalQuantitySold += record.getQuantitySold();

            LocalDate date = record.getDate();

            if (firstRecordedDate == null
                    || date.isBefore(firstRecordedDate)) {
                firstRecordedDate = date;
            }

            if (latestRecordedDate == null
                    || date.isAfter(latestRecordedDate)) {
                latestRecordedDate = date;
            }
        }
    }
}