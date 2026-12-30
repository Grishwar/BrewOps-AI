
package com.brewops.backend.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import com.brewops.backend.dto.MonthlyRevenueResponse;
import com.brewops.backend.repository.MonthlyRevenueRepository;

@Service
public class MonthlyRevenueService {

    private final MonthlyRevenueRepository repository;
    private final BranchStaffService branchStaffService;

    public MonthlyRevenueService(
            MonthlyRevenueRepository repository,
            BranchStaffService branchStaffService) {

        this.repository = repository;
        this.branchStaffService = branchStaffService;
    }

    // Global monthly revenue for SUPER_ADMIN and BUSINESS_ANALYST
    public List<MonthlyRevenueResponse> getMonthlyRevenue() {

        List<Object[]> results = repository.findMonthlyRevenue();

        return convertResults(results);
    }

    // Monthly revenue for an assigned branch
    public List<MonthlyRevenueResponse> getMonthlyRevenueByBranch(
            Long branchId,
            String email) {

        boolean hasAccess = branchStaffService
                .getMyAssignments(email)
                .stream()
                .anyMatch(assignment ->
                        assignment.getBranchId().equals(branchId)
                );

        if (!hasAccess) {
            throw new AccessDeniedException(
                    "You are not assigned to this branch"
            );
        }

        List<Object[]> results =
                repository.findMonthlyRevenueByBranch(branchId);

        return convertResults(results);
    }

    // Convert database results into response DTOs
    private List<MonthlyRevenueResponse> convertResults(
            List<Object[]> results) {

        return results.stream()
                .map(row -> new MonthlyRevenueResponse(
                        ((Number) row[0]).intValue(),
                        ((Number) row[1]).intValue(),
                        row[2] == null
                                ? BigDecimal.ZERO
                                : (BigDecimal) row[2]
                ))
                .toList();
    }
}
