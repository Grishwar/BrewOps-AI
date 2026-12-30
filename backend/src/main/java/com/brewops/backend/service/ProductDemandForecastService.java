
package com.brewops.backend.service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.brewops.backend.dto.DailyProductDemandResponse;

@Service
public class ProductDemandForecastService {

    private final ProductDemandHistoryService productDemandHistoryService;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    private static final String FASTAPI_URL =
            "http://127.0.0.1:8000/product-demand/forecast";

    public ProductDemandForecastService(
            ProductDemandHistoryService productDemandHistoryService) {

        this.productDemandHistoryService =
                productDemandHistoryService;

        this.httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .build();

        this.objectMapper = new ObjectMapper();
    }

    public Map<String, Object> forecastGlobalProductDemand(
            String email,
            int historyDays,
            int forecastDays) {

        validateParameters(historyDays, forecastDays);

        LocalDate startDate =
                LocalDate.now().minusDays(historyDays - 1L);

        List<DailyProductDemandResponse> history =
                productDemandHistoryService.getGlobalDailyDemand(
                        historyDays,
                        email
                );

        return callProductDemandForecast(
                history,
                historyDays,
                forecastDays
        );
    }

    public Map<String, Object> forecastBranchProductDemand(
            String email,
            Long branchId,
            int historyDays,
            int forecastDays) {

        validateParameters(historyDays, forecastDays);

        if (branchId == null || branchId <= 0) {
            throw new IllegalArgumentException(
                    "A valid branch ID is required"
            );
        }

        List<DailyProductDemandResponse> history =
                productDemandHistoryService.getBranchDailyDemand(
                        branchId,
                        historyDays,
                        email
                );

        return callProductDemandForecast(
                history,
                historyDays,
                forecastDays
        );
    }

    private Map<String, Object> callProductDemandForecast(
            List<DailyProductDemandResponse> history,
            int historyDays,
            int forecastDays) {

        List<Map<String, Object>> demandRecords =
                new ArrayList<>();

        for (DailyProductDemandResponse record : history) {

            Map<String, Object> demandRecord =
                    new LinkedHashMap<>();

            demandRecord.put("branch_id", record.getBranchId());
            demandRecord.put("branch_name", record.getBranchName());
            demandRecord.put("product_id", record.getProductId());
            demandRecord.put("product_name", record.getProductName());
            demandRecord.put("demand_date", record.getDate().toString());
            demandRecord.put("quantity_sold", record.getQuantitySold());

            demandRecords.add(demandRecord);
        }

        Map<String, Object> requestBody =
                new LinkedHashMap<>();

        requestBody.put("history_days", historyDays);
        requestBody.put("forecast_days", forecastDays);
        requestBody.put("demand_records", demandRecords);

        try {

            String jsonBody =
                    objectMapper.writeValueAsString(requestBody);

            System.out.println(
                    "Sending product demand forecast request to FastAPI"
            );

            System.out.println("HTTP Version: HTTP/1.1");

            System.out.println(
                    "Request JSON characters: " + jsonBody.length()
            );

            System.out.println(
                    "Request UTF-8 bytes: "
                            + jsonBody.getBytes(StandardCharsets.UTF_8).length
            );

            System.out.println(
                    "Product demand observations: "
                            + demandRecords.size()
            );

            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(FASTAPI_URL))
                    .version(HttpClient.Version.HTTP_1_1)
                    .header(
                            "Content-Type",
                            "application/json; charset=UTF-8"
                    )
                    .header("Accept", "application/json")
                    .POST(
                            HttpRequest.BodyPublishers.ofString(
                                    jsonBody,
                                    StandardCharsets.UTF_8
                            )
                    )
                    .build();

            HttpResponse<String> httpResponse =
                    httpClient.send(
                            httpRequest,
                            HttpResponse.BodyHandlers.ofString()
                    );

            System.out.println(
                    "FastAPI HTTP Status: " + httpResponse.statusCode()
            );

            if (httpResponse.statusCode() < 200
                    || httpResponse.statusCode() >= 300) {

                throw new IllegalStateException(
                        "FastAPI product demand forecasting failed. HTTP "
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
                        "FastAPI returned an empty product demand response"
                );
            }

            return response;

        } catch (IOException error) {

            throw new IllegalStateException(
                    "Failed to communicate with FastAPI product demand service",
                    error
            );

        } catch (InterruptedException error) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Product demand forecasting request was interrupted",
                    error
            );
        }
    }

    private void validateParameters(
            int historyDays,
            int forecastDays) {

        if (historyDays < 1 || historyDays > 365) {
            throw new IllegalArgumentException(
                    "History days must be between 1 and 365"
            );
        }

        if (forecastDays < 1 || forecastDays > 30) {
            throw new IllegalArgumentException(
                    "Forecast days must be between 1 and 30"
            );
        }
    }
}
