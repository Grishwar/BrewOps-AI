
package com.brewops.backend.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.brewops.backend.service.SalesAnomalyDetectionService;

@RestController
@RequestMapping("/api/ai/anomalies")
public class SalesAnomalyDetectionController {

    private final SalesAnomalyDetectionService anomalyDetectionService;

    public SalesAnomalyDetectionController(
            SalesAnomalyDetectionService anomalyDetectionService) {

        this.anomalyDetectionService = anomalyDetectionService;
    }

    @GetMapping("/sales/global")
    public ResponseEntity<Map<String, Object>> detectGlobalSalesAnomalies(
            Authentication authentication,
            @RequestParam(defaultValue = "90") int historyDays) {

        return ResponseEntity.ok(
                anomalyDetectionService.detectGlobalSalesAnomalies(
                        authentication.getName(),
                        historyDays
                )
        );
    }

    @GetMapping("/sales/branch/{branchId}")
    public ResponseEntity<Map<String, Object>> detectBranchSalesAnomalies(
            Authentication authentication,
            @PathVariable Long branchId,
            @RequestParam(defaultValue = "90") int historyDays) {

        return ResponseEntity.ok(
                anomalyDetectionService.detectBranchSalesAnomalies(
                        authentication.getName(),
                        branchId,
                        historyDays
                )
        );
    }
}
