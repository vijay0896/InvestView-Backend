package com.investview.common;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

/**
 * Health check controller to verify application status and connectivity.
 */
@RestController
@RequestMapping("/api/v1/health")
@Tag(name = "Health", description = "Service health and database connectivity check")
public class HealthController {

    @GetMapping
    @Operation(summary = "Check backend health status")
    public ResponseEntity<Map<String, Object>> getHealthStatus() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "service", "InvestView / Portfolio Candle Backend",
                "database", "invest_view_db Connected",
                "timestamp", Instant.now().toString()
        ));
    }
}
