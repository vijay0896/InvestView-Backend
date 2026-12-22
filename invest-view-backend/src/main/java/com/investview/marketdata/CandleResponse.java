package com.investview.marketdata;

import java.math.BigDecimal;

/**
 * Response DTO representing a single cached OHLC candle.
 */
public record CandleResponse(
        long time,
        BigDecimal open,
        BigDecimal high,
        BigDecimal low,
        BigDecimal close
) {
    public static CandleResponse fromEntity(StockCandle candle) {
        return new CandleResponse(
                candle.getCandleTime(),
                candle.getOpenPrice(),
                candle.getHighPrice(),
                candle.getLowPrice(),
                candle.getClosePrice()
        );
    }
}
