
package com.brewops.backend.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import com.brewops.backend.dto.DailySalesResponse;
import com.brewops.backend.entity.Branch;
import com.brewops.backend.repository.BranchRepository;

@Service
public class SalesForecastService {

    private final SalesHistoryService salesHistoryService;
    private final BranchRepository branchRepository;
    private final RestClient restClient;

    public SalesForecastService(
            SalesHistoryService salesHistoryService,
            BranchRepository branchRepository) {

        this.salesHistoryService = salesHistoryService;
        this.branchRepository = branchRepository;

        this.restClient = RestClient.builder()
                .baseUrl("http://127.0.0.1:8000")
                .build();
    }

    public Map<String, Object> forecastGlobalSales(
            String email,
            int historyDays,
            int forecastDays) {

        validateDays(historyDays, forecastDays);

        LocalDate startDate =
                LocalDate.now().minusDays(historyDays - 1L);

        List<DailySalesResponse> history =
                salesHistoryService.getGlobalDailySales(
                        email,
                        startDate.atStartOfDay()
                );

        List<Double> historicalSales =
                buildHistoricalSales(history, startDate, historyDays);

        return callGlobalForecast(historicalSales, forecastDays);
    }

    public Map<String, Object> forecastBranchSales(
            String email,
            Long branchId,
            int historyDays,
            int forecastDays) {

        validateDays(historyDays, forecastDays);

        // Validate branch ID.
        if (branchId == null || branchId <= 0) {
            throw new IllegalArgumentException(
                    "A valid branch ID is required"
            );
        }

        // Verify that the branch exists.
        Branch branch = branchRepository.findById(branchId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Branch not found with ID: " + branchId
                        )
                );

        // Only active branches can generate forecasts.
        if (!branch.isActive()) {
            throw new IllegalArgumentException(
                    "Cannot generate forecast for an inactive branch"
            );
        }

        LocalDate startDate =
                LocalDate.now().minusDays(historyDays - 1L);

        // SalesHistoryService performs role and branch-assignment checks.
        List<DailySalesResponse> history =
                salesHistoryService.getBranchDailySales(
                        email,
                        branchId,
                        startDate.atStartOfDay()
                );

        List<Double> historicalSales =
                buildHistoricalSales(history, startDate, historyDays);

        return callBranchForecast(
                branchId,
                historicalSales,
                forecastDays,
                startDate
        );
    }

    private List<Double> buildHistoricalSales(
            List<DailySalesResponse> history,
            LocalDate startDate,
            int historyDays) {

        Map<LocalDate, BigDecimal> revenueByDate =
                history.stream().collect(Collectors.toMap(
                        DailySalesResponse::getDate,
                        DailySalesResponse::getRevenue,
                        BigDecimal::add
                ));

        List<Double> historicalSales = new ArrayList<>();

        for (int i = 0; i < historyDays; i++) {

            LocalDate date = startDate.plusDays(i);

            BigDecimal revenue = revenueByDate.getOrDefault(
                    date,
                    BigDecimal.ZERO
            );

            historicalSales.add(revenue.doubleValue());
        }

        if (historicalSales.stream().allMatch(value -> value == 0.0)) {
            throw new IllegalStateException(
                    "No completed-order sales data is available for forecasting"
            );
        }

        return historicalSales;
    }

    private Map<String, Object> callGlobalForecast(
            List<Double> historicalSales,
            int forecastDays) {

        System.out.println(
                "Sending global forecast request to FastAPI"
        );

        Map<String, Object> response = restClient.get()
                .uri(uriBuilder -> {
                    uriBuilder.path("/forecast/sales");

                    for (Double sale : historicalSales) {
                        uriBuilder.queryParam("historical_sales", sale);
                    }

                    uriBuilder.queryParam("forecast_days", forecastDays);

                    return uriBuilder.build();
                })
                .retrieve()
                .body(Map.class);

        return validateResponse(response);
    }

    private Map<String, Object> callBranchForecast(
            Long branchId,
            List<Double> historicalSales,
            int forecastDays,
            LocalDate startDate) {

        System.out.println(
                "Sending branch forecast request to FastAPI for branch "
                        + branchId
        );

        Map<String, Object> response = restClient.get()
                .uri(uriBuilder -> {
                    uriBuilder.path("/forecast/branch/{branchId}");

                    for (Double sale : historicalSales) {
                        uriBuilder.queryParam("historical_sales", sale);
                    }

                    uriBuilder.queryParam("forecast_days", forecastDays);
                    uriBuilder.queryParam("start_date", startDate);

                    return uriBuilder.build(branchId);
                })
                .retrieve()
                .body(Map.class);

        return validateResponse(response);
    }

    private Map<String, Object> validateResponse(
            Map<String, Object> response) {

        if (response == null) {
            throw new IllegalStateException(
                    "FastAPI returned an empty response"
            );
        }

        return response;
    }

    private void validateDays(
            int historyDays,
            int forecastDays) {

        if (historyDays < 3 || historyDays > 365) {
            throw new IllegalArgumentException(
                    "History days must be between 3 and 365"
            );
        }

        if (forecastDays < 1 || forecastDays > 30) {
            throw new IllegalArgumentException(
                    "Forecast days must be between 1 and 30"
            );
        }
    }
}
