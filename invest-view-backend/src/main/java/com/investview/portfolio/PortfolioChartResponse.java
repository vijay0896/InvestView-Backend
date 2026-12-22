package com.investview.portfolio;

import java.math.BigDecimal;
import java.util.List;

/**
 * Aggregated portfolio candlestick chart response.
 */
public record PortfolioChartResponse(
        String timeframe,
        ChartMode mode,
        BigDecimal totalInvested,
        int holdingsCount,
        List<OhlcCandleResponse> candles
) {
}
