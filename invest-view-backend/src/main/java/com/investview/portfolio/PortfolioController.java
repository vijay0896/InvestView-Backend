package com.investview.portfolio;

import com.investview.common.config.OpenApiConfig;
import com.investview.common.exception.BusinessException;
import com.investview.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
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

import java.util.UUID;

/**
 * Protected REST endpoints for portfolio holdings CRUD and aggregated OHLC candlestick chart.
 */
@RestController
@RequestMapping("/api/v1/portfolio")
@Tag(name = "Portfolio", description = "Protected portfolio holdings CRUD and aggregated OHLC chart endpoints")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)
public class PortfolioController {

    private final PortfolioService portfolioService;

    public PortfolioController(PortfolioService portfolioService) {
        this.portfolioService = portfolioService;
    }

    @GetMapping("/holdings")
    @Operation(summary = "List all stock holdings with portfolio summary (total holdings, invested, current value, profit, return %)")
    public ResponseEntity<ApiResponse<PortfolioHoldingsResponse>> getHoldings(Authentication authentication) {
        UUID userId = extractUserId(authentication);
        PortfolioHoldingsResponse response = portfolioService.getHoldings(userId);
        return ResponseEntity.ok(ApiResponse.success("Holdings fetched successfully", response));
    }

    @PostMapping("/holdings")
    @Operation(summary = "Add a new stock holding to the user's portfolio")
    public ResponseEntity<ApiResponse<HoldingResponse>> addHolding(
            Authentication authentication,
            @Valid @RequestBody AddHoldingRequest request) {
        UUID userId = extractUserId(authentication);
        HoldingResponse created = portfolioService.addHolding(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Holding added successfully", created));
    }

    @PutMapping("/holdings/{id}")
    @Operation(summary = "Update quantity, average buy price, or buy date of an existing holding")
    public ResponseEntity<ApiResponse<HoldingResponse>> updateHolding(
            Authentication authentication,
            @Parameter(description = "Holding UUID") @PathVariable UUID id,
            @Valid @RequestBody UpdateHoldingRequest request) {
        UUID userId = extractUserId(authentication);
        HoldingResponse updated = portfolioService.updateHolding(userId, id, request);
        return ResponseEntity.ok(ApiResponse.success("Holding updated successfully", updated));
    }

    @DeleteMapping("/holdings/{id}")
    @Operation(summary = "Delete a holding from the user's portfolio")
    public ResponseEntity<ApiResponse<Void>> deleteHolding(
            Authentication authentication,
            @Parameter(description = "Holding UUID") @PathVariable UUID id) {
        UUID userId = extractUserId(authentication);
        portfolioService.deleteHolding(userId, id);
        return ResponseEntity.ok(ApiResponse.success("Holding deleted successfully", null));
    }

    @GetMapping("/chart")
    @Operation(summary = "Get aggregated portfolio OHLC candlestick chart data (TradingView format)")
    public ResponseEntity<ApiResponse<PortfolioChartResponse>> getPortfolioChart(
            Authentication authentication,
            @Parameter(description = "Candle timeframe", example = "15m")
            @RequestParam(defaultValue = "15m") String timeframe,
            @Parameter(description = "Display mode: VALUE (INR) or PERCENT (%)", example = "PERCENT")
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
