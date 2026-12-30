
package com.brewops.backend.service;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.brewops.backend.dto.DailyIngredientConsumptionResponse;
import com.brewops.backend.dto.InventoryConsumptionResponse;
import com.brewops.backend.repository.InventoryConsumptionRepository;

@Service
@Transactional(readOnly = true)
public class InventoryConsumptionService {

    private final InventoryConsumptionRepository repository;

    public InventoryConsumptionService(
            InventoryConsumptionRepository repository) {
        this.repository = repository;
    }

    // Existing cumulative ingredient consumption.
    public List<InventoryConsumptionResponse> getIngredientConsumption() {

        List<Object[]> results = repository.findIngredientConsumption();

        return results.stream()
                .map(row -> new InventoryConsumptionResponse(
                        ((Number) row[0]).longValue(),
                        (String) row[1],
                        ((Number) row[2]).longValue(),
                        (String) row[3],
                        (String) row[4],
                        row[5] == null
                                ? BigDecimal.ZERO
                                : (BigDecimal) row[5]
                ))
                .toList();
    }

    // Daily ingredient consumption for a selected date range.
    public List<DailyIngredientConsumptionResponse>
            getDailyIngredientConsumption(
                    int historyDays) {

        if (historyDays < 1 || historyDays > 365) {
            throw new IllegalArgumentException(
                    "History days must be between 1 and 365"
            );
        }

        LocalDate endDate = LocalDate.now().plusDays(1);
        LocalDate startDate = endDate.minusDays(historyDays);

        List<Object[]> results =
                repository.findDailyIngredientConsumption(
                        startDate.atStartOfDay(),
                        endDate.atStartOfDay()
                );

        return results.stream()
                .map(row -> new DailyIngredientConsumptionResponse(
                        ((Number) row[0]).longValue(),
                        (String) row[1],
                        ((Number) row[2]).longValue(),
                        (String) row[3],
                        (String) row[4],
                        convertToLocalDate(row[5]),
                        row[6] == null
                                ? BigDecimal.ZERO
                                : (BigDecimal) row[6]
                ))
                .toList();
    }

    // Handle the date value returned by Hibernate.
    private LocalDate convertToLocalDate(Object value) {

        if (value instanceof LocalDate date) {
            return date;
        }

        if (value instanceof Date date) {
            return date.toLocalDate();
        }

        throw new IllegalStateException(
                "Unexpected consumption date type: "
                        + (value == null
                                ? "null"
                                : value.getClass().getName())
        );
    }
}
