package com.investview.marketdata;

import com.investview.common.response.ApiResponse;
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
public class MarketDataController {

    private final MarketDataService marketDataService;

    public MarketDataController(MarketDataService marketDataService) {
        this.marketDataService = marketDataService;
    }

    @GetMapping("/candles/{symbol}")
    public ResponseEntity<ApiResponse<List<CandleResponse>>> getCandles(
            @PathVariable String symbol,
            @RequestParam(defaultValue = "15m") String timeframe) {
        List<CandleResponse> candles = marketDataService.getCandles(symbol, timeframe);
        return ResponseEntity.ok(ApiResponse.success("Candles fetched successfully", candles));
    }

    @PostMapping("/sync/{symbol}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> syncSymbol(
            @PathVariable String symbol,
            @RequestParam(defaultValue = "15m") String timeframe) {
        int upserted = marketDataService.syncSymbol(symbol, timeframe);
        return ResponseEntity.ok(ApiResponse.success(
                "Market data synced successfully",
                Map.of("symbol", symbol.trim().toUpperCase(), "timeframe", timeframe, "candlesUpserted", upserted)
        ));
    }

    @PostMapping("/sync")
    public ResponseEntity<ApiResponse<SyncResultResponse>> syncAllHoldings() {
        SyncResultResponse result = marketDataService.syncAllActiveHoldings();
        return ResponseEntity.ok(ApiResponse.success("All active holdings synced", result));
    }
}
