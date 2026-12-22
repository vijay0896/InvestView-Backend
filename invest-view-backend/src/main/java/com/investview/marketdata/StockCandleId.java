package com.investview.marketdata;

import java.io.Serializable;
import java.util.Objects;

/**
 * Composite primary key for {@link StockCandle} matching (symbol, timeframe, candle_time).
 */
public class StockCandleId implements Serializable {

    private String symbol;
    private String timeframe;
    private Long candleTime;

    public StockCandleId() {
    }

    public StockCandleId(String symbol, String timeframe, Long candleTime) {
        this.symbol = symbol;
        this.timeframe = timeframe;
        this.candleTime = candleTime;
    }

    public String getSymbol() {
        return symbol;
    }

    public void setSymbol(String symbol) {
        this.symbol = symbol;
    }

    public String getTimeframe() {
        return timeframe;
    }

    public void setTimeframe(String timeframe) {
        this.timeframe = timeframe;
    }

    public Long getCandleTime() {
        return candleTime;
    }

    public void setCandleTime(Long candleTime) {
        this.candleTime = candleTime;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof StockCandleId that)) return false;
        return Objects.equals(symbol, that.symbol)
                && Objects.equals(timeframe, that.timeframe)
                && Objects.equals(candleTime, that.candleTime);
    }

    @Override
    public int hashCode() {
        return Objects.hash(symbol, timeframe, candleTime);
    }
}
