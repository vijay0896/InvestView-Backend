package com.investview.portfolio;

import java.math.BigDecimal;

/**
 * TradingView lightweight-charts compatible OHLC candle payload.
 */
public record OhlcCandleResponse(
        long time,
        BigDecimal open,
        BigDecimal high,
        BigDecimal low,
        BigDecimal close
) {
}
