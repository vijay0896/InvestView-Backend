package com.investview.portfolio;

import com.investview.common.exception.BusinessException;
import com.investview.common.response.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Protected REST endpoints for portfolio holdings CRUD and aggregated OHLC candlestick chart.
 */
@RestController
@RequestMapping("/api/v1/portfolio")
public class PortfolioController {

    private final PortfolioService portfolioService;

    public PortfolioController(PortfolioService portfolioService) {
        this.portfolioService = portfolioService;
    }

    @GetMapping("/holdings")
    public ResponseEntity<ApiResponse<List<HoldingResponse>>> getHoldings(Authentication authentication) {
        UUID userId = extractUserId(authentication);
        List<HoldingResponse> holdings = portfolioService.getHoldings(userId);
        return ResponseEntity.ok(ApiResponse.success("Holdings fetched successfully", holdings));
    }

    @PostMapping("/holdings")
    public ResponseEntity<ApiResponse<HoldingResponse>> addHolding(
            Authentication authentication,
            @Valid @RequestBody AddHoldingRequest request) {
        UUID userId = extractUserId(authentication);
        HoldingResponse created = portfolioService.addHolding(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Holding added successfully", created));
    }

    @PutMapping("/holdings/{id}")
    public ResponseEntity<ApiResponse<HoldingResponse>> updateHolding(
            Authentication authentication,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateHoldingRequest request) {
        UUID userId = extractUserId(authentication);
        HoldingResponse updated = portfolioService.updateHolding(userId, id, request);
        return ResponseEntity.ok(ApiResponse.success("Holding updated successfully", updated));
    }

    @DeleteMapping("/holdings/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteHolding(
            Authentication authentication,
            @PathVariable UUID id) {
        UUID userId = extractUserId(authentication);
        portfolioService.deleteHolding(userId, id);
        return ResponseEntity.ok(ApiResponse.success("Holding deleted successfully", null));
    }

    @GetMapping("/chart")
    public ResponseEntity<ApiResponse<PortfolioChartResponse>> getPortfolioChart(
            Authentication authentication,
            @RequestParam(defaultValue = "15m") String timeframe,
            @RequestParam(defaultValue = "VALUE") String mode) {
        UUID userId = extractUserId(authentication);
        ChartMode chartMode = parseMode(mode);
        PortfolioChartResponse chart = portfolioService.getPortfolioChart(userId, timeframe, chartMode);
        return ResponseEntity.ok(ApiResponse.success("Portfolio chart generated successfully", chart));
    }

    private UUID extractUserId(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof UUID userId)) {
            throw new BusinessException("Unauthorized access", HttpStatus.UNAUTHORIZED);
        }
        return userId;
    }

    private ChartMode parseMode(String mode) {
        try {
            return ChartMode.valueOf(mode.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(
                    "Unsupported chart mode '" + mode + "'. Allowed values: VALUE, PERCENT",
                    HttpStatus.BAD_REQUEST
            );
        }
    }
}
