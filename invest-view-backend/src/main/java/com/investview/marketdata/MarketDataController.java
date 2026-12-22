package com.investview.marketdata;

import com.investview.common.config.OpenApiConfig;
import com.investview.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * REST endpoints for cached stock candles and manual Yahoo Finance sync triggers.
 */
@RestController
@RequestMapping("/api/v1/market")
@Tag(name = "Market Data", description = "Protected cached candle queries and manual Yahoo Finance sync triggers")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)
public class MarketDataController {

    private final MarketDataService marketDataService;

    public MarketDataController(MarketDataService marketDataService) {
        this.marketDataService = marketDataService;
    }

    @GetMapping("/candles/{symbol}")
    @Operation(summary = "Get cached OHLC candles for a single stock symbol")
    public ResponseEntity<ApiResponse<List<CandleResponse>>> getCandles(
            @Parameter(description = "Stock symbol", example = "RELIANCE.NS") @PathVariable String symbol,
            @Parameter(description = "Candle timeframe: 15m, 1h, or 1d", example = "15m")
            @RequestParam(defaultValue = "15m") String timeframe) {
        List<CandleResponse> candles = marketDataService.getCandles(symbol, timeframe);
        return ResponseEntity.ok(ApiResponse.success("Candles fetched successfully", candles));
    }

    @PostMapping("/sync/{symbol}")
    @Operation(summary = "Sync OHLC candles from Yahoo Finance for a single stock symbol")
    public ResponseEntity<ApiResponse<Map<String, Object>>> syncSymbol(
            @Parameter(description = "Stock symbol in stocks_master", example = "RELIANCE.NS") @PathVariable String symbol,
            @Parameter(description = "Candle timeframe: 15m, 1h, or 1d", example = "15m")
            @RequestParam(defaultValue = "15m") String timeframe) {
        int upserted = marketDataService.syncSymbol(symbol, timeframe);
        return ResponseEntity.ok(ApiResponse.success(
                "Market data synced successfully",
                Map.of("symbol", symbol.trim().toUpperCase(), "timeframe", timeframe, "candlesUpserted", upserted)
        ));
    }

    @PostMapping("/sync")
    @Operation(summary = "Sync 15m and 1d candles for all distinct symbols held in portfolios")
    public ResponseEntity<ApiResponse<SyncResultResponse>> syncAllHoldings() {
        SyncResultResponse result = marketDataService.syncAllActiveHoldings();
        return ResponseEntity.ok(ApiResponse.success("All active holdings synced", result));
    }
}
