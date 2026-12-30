
package com.brewops.backend.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;

import com.brewops.backend.dto.BranchDashboardResponse;
import com.brewops.backend.repository.BranchDashboardRepository;

@Service
public class BranchDashboardService {

    private final BranchDashboardRepository dashboardRepository;

    public BranchDashboardService(
            BranchDashboardRepository dashboardRepository) {
        this.dashboardRepository = dashboardRepository;
    }

    public List<BranchDashboardResponse> getBranchPerformance() {

        List<Object[]> results =
                dashboardRepository.findBranchPerformance();

        return results.stream()
                .map(row -> new BranchDashboardResponse(
                        ((Number) row[0]).longValue(),
                        (String) row[1],
                        ((Number) row[2]).longValue(),
                        ((Number) row[3]).longValue(),
                        row[4] == null
                                ? BigDecimal.ZERO
                                : new BigDecimal(row[4].toString())
                ))
                .toList();
    }
}
