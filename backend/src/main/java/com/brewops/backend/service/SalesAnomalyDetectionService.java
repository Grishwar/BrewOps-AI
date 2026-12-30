
package com.brewops.backend.service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.brewops.backend.dto.DailySalesResponse;
import com.brewops.backend.entity.Branch;
import com.brewops.backend.repository.BranchRepository;

@Service
public class SalesAnomalyDetectionService {

    private final SalesHistoryService salesHistoryService;
    private final BranchRepository branchRepository;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    private static final String FASTAPI_URL =
            "http://127.0.0.1:8000/sales/anomalies";

    public SalesAnomalyDetectionService(
            SalesHistoryService salesHistoryService,
            BranchRepository branchRepository) {

        this.salesHistoryService = salesHistoryService;
        this.branchRepository = branchRepository;

        this.httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .build();

        this.objectMapper = new ObjectMapper();
    }

    public Map<String, Object> detectGlobalSalesAnomalies(
            String email,
            int historyDays) {

        validateHistoryDays(historyDays);

        LocalDate startDate =
                LocalDate.now().minusDays(historyDays - 1L);

        List<DailySalesResponse> history =
                salesHistoryService.getGlobalDailySales(
                        email,
                        startDate.atStartOfDay()
                );

        return callAnomalyDetection(history, historyDays);
    }

    public Map<String, Object> detectBranchSalesAnomalies(
            String email,
            Long branchId,
            int historyDays) {

        validateHistoryDays(historyDays);

        if (branchId == null || branchId <= 0) {
            throw new IllegalArgumentException(
                    "A valid branch ID is required"
            );
        }

        Branch branch = branchRepository.findById(branchId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Branch not found with ID: " + branchId
                        )
                );

        if (!branch.isActive()) {
            throw new IllegalArgumentException(
                    "Cannot detect anomalies for an inactive branch"
            );
        }

        LocalDate startDate =
                LocalDate.now().minusDays(historyDays - 1L);

        List<DailySalesResponse> history =
                salesHistoryService.getBranchDailySales(
                        email,
                        branchId,
                        startDate.atStartOfDay()
                );

        return callAnomalyDetection(history, historyDays);
    }

    private Map<String, Object> callAnomalyDetection(
            List<DailySalesResponse> history,
            int historyDays) {

        List<Map<String, Object>> salesRecords =
                new ArrayList<>();

        for (DailySalesResponse record : history) {

            Map<String, Object> salesRecord =
                    new LinkedHashMap<>();

            salesRecord.put(
                    "date",
                    record.getDate().toString()
            );

            salesRecord.put(
                    "revenue",
                    record.getRevenue()
            );

            salesRecords.add(salesRecord);
        }

        Map<String, Object> requestBody = new LinkedHashMap<>();

        requestBody.put("history_days", historyDays);
        requestBody.put("sales_records", salesRecords);

        try {
            String jsonBody =
                    objectMapper.writeValueAsString(requestBody);

            System.out.println(
                    "Sending sales anomaly detection request to FastAPI"
            );

            System.out.println(
                    "HTTP Version: HTTP/1.1"
            );

            System.out.println(
                    "Request JSON characters: " + jsonBody.length()
            );

            System.out.println(
                    "Request UTF-8 bytes: "
                            + jsonBody.getBytes(
                                    java.nio.charset.StandardCharsets.UTF_8
                            ).length
            );

            System.out.println(
                    "Sales observations: " + salesRecords.size()
            );

            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(FASTAPI_URL))
                    .version(HttpClient.Version.HTTP_1_1)
                    .header(
                            "Content-Type",
                            "application/json; charset=UTF-8"
                    )
                    .header(
                            "Accept",
                            "application/json"
                    )
                    .POST(
                            HttpRequest.BodyPublishers.ofString(
                                    jsonBody,
                                    java.nio.charset.StandardCharsets.UTF_8
                            )
                    )
                    .build();

            HttpResponse<String> httpResponse =
                    httpClient.send(
                            httpRequest,
                            HttpResponse.BodyHandlers.ofString()
                    );

            System.out.println(
                    "FastAPI HTTP Status: "
                            + httpResponse.statusCode()
            );

            if (httpResponse.statusCode() < 200
                    || httpResponse.statusCode() >= 300) {

                throw new IllegalStateException(
                        "FastAPI anomaly detection failed. HTTP "
                                + httpResponse.statusCode()
                                + ": " + httpResponse.body()
                );
            }

            Map<String, Object> response =
                    objectMapper.readValue(
                            httpResponse.body(),
                            new TypeReference<Map<String, Object>>() {}
                    );

            if (response == null) {
                throw new IllegalStateException(
                        "FastAPI returned an empty response"
                );
            }

            return response;

        } catch (IOException error) {

            throw new IllegalStateException(
                    "Failed to communicate with FastAPI anomaly detection service",
                    error
            );

        } catch (InterruptedException error) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Sales anomaly detection request was interrupted",
                    error
            );
        }
    }

    private void validateHistoryDays(int historyDays) {

        if (historyDays < 1 || historyDays > 365) {
            throw new IllegalArgumentException(
                    "History days must be between 1 and 365"
            );
        }
    }
}
