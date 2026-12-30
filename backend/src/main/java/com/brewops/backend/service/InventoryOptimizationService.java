
package com.brewops.backend.service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.brewops.backend.dto.DailyIngredientConsumptionResponse;
import com.brewops.backend.dto.InventoryResponse;

@Service
public class InventoryOptimizationService {

    private final InventoryConsumptionService consumptionService;
    private final InventoryService inventoryService;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public InventoryOptimizationService(
            InventoryConsumptionService consumptionService,
            InventoryService inventoryService) {

        this.consumptionService = consumptionService;
        this.inventoryService = inventoryService;

        // Configure Jackson date serialization.
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());

        // Serialize LocalDate as yyyy-MM-dd instead of [year, month, day].
        this.objectMapper.disable(
                SerializationFeature.WRITE_DATES_AS_TIMESTAMPS
        );

        // Explicitly use HTTP/1.1 for FastAPI communication.
        this.httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public Map<String, Object> optimizeInventory(
            int historyDays,
            int forecastDays) {

        if (historyDays < 1 || historyDays > 365) {
            throw new IllegalArgumentException(
                    "History days must be between 1 and 365");
        }

        if (forecastDays < 1 || forecastDays > 30) {
            throw new IllegalArgumentException(
                    "Forecast days must be between 1 and 30");
        }

        List<DailyIngredientConsumptionResponse> consumptionRecords =
                consumptionService.getDailyIngredientConsumption(
                        historyDays);

        List<InventoryResponse> inventoryItems =
                inventoryService.getAllInventory();

        List<Map<String, Object>> consumptionData =
                consumptionRecords.stream()
                        .map(this::toConsumptionMap)
                        .toList();

        List<Map<String, Object>> inventoryData =
                inventoryItems.stream()
                        .map(this::toInventoryMap)
                        .toList();

        Map<String, Object> requestBody = new LinkedHashMap<>();

        requestBody.put("history_days", historyDays);
        requestBody.put("forecast_days", forecastDays);

        // Keep false until daily consumption coverage is verified.
        requestBody.put("daily_coverage_complete", false);

        requestBody.put("consumption_records", consumptionData);
        requestBody.put("inventory_items", inventoryData);

        try {
            String jsonRequest =
                    objectMapper.writeValueAsString(requestBody);

            byte[] requestBytes =
                    jsonRequest.getBytes(StandardCharsets.UTF_8);

            System.out.println(
                    "Sending inventory optimization request");

            System.out.println(
                    "HTTP Version: HTTP/1.1");

            System.out.println(
                    "Request JSON characters: " + jsonRequest.length());

            System.out.println(
                    "Request UTF-8 bytes: " + requestBytes.length);

            System.out.println(
                    "Inventory items: " + inventoryData.size());

            System.out.println(
                    "Consumption records: " + consumptionData.size());

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(
                            "http://127.0.0.1:8000/inventory/optimize"))
                    .version(HttpClient.Version.HTTP_1_1)
                    .timeout(Duration.ofSeconds(60))
                    .header(
                            "Content-Type",
                            "application/json; charset=UTF-8")
                    .header("Accept", "application/json")
                    .POST(
                            HttpRequest.BodyPublishers.ofByteArray(
                                    requestBytes))
                    .build();

            HttpResponse<String> response =
                    httpClient.send(
                            request,
                            HttpResponse.BodyHandlers.ofString(
                                    StandardCharsets.UTF_8));

            System.out.println(
                    "FastAPI HTTP Status: " + response.statusCode());

            if (response.statusCode() < 200
                    || response.statusCode() >= 300) {

                System.err.println(
                        "FastAPI Error Response: " + response.body());

                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "FastAPI returned HTTP "
                                + response.statusCode());
            }

            return objectMapper.readValue(
                    response.body(),
                    new TypeReference<Map<String, Object>>() {}
            );

        } catch (JsonProcessingException exception) {

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Inventory optimization JSON processing failed",
                    exception
            );

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Inventory optimization request was interrupted",
                    exception
            );

        } catch (IOException exception) {

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Unable to communicate with FastAPI",
                    exception
            );
        }
    }

    private Map<String, Object> toConsumptionMap(
            DailyIngredientConsumptionResponse record) {

        Map<String, Object> data = new LinkedHashMap<>();

        data.put("branch_id", record.getBranchId());
        data.put("branch_name", record.getBranchName());
        data.put("ingredient_id", record.getIngredientId());
        data.put("ingredient_name", record.getIngredientName());
        data.put("unit", record.getUnit());
        data.put("consumption_date", record.getConsumptionDate());
        data.put("quantity", record.getQuantityConsumed());

        return data;
    }

    private Map<String, Object> toInventoryMap(
            InventoryResponse inventory) {

        Map<String, Object> data = new LinkedHashMap<>();

        data.put("branch_id", inventory.getBranchId());
        data.put("branch_name", inventory.getBranchName());
        data.put("ingredient_id", inventory.getIngredientId());
        data.put("ingredient_name", inventory.getIngredientName());
        data.put("unit", inventory.getUnit());
        data.put(
                "available_quantity",
                inventory.getAvailableQuantity());
        data.put(
                "minimum_stock_level",
                inventory.getMinimumStockLevel());

        return data;
    }
}
