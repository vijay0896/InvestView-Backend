package com.investview.marketdata;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Time-series JPA Entity representing cached OHLC candles from Yahoo Finance.
 * Uses composite primary key (symbol, timeframe, candle_time) for fast range queries.
 */
@Entity
@Table(name = "stock_candles")
@IdClass(StockCandleId.class)
public class StockCandle {

    @Id
    @Column(name = "symbol", length = 25, nullable = false)
    private String symbol;

    @Id
    @Column(name = "timeframe", length = 10, nullable = false)
    private String timeframe;

    @Id
    @Column(name = "candle_time", nullable = false)
    private Long candleTime; // UNIX epoch seconds for TradingView lightweight-charts

    @Column(name = "open_price", precision = 18, scale = 4, nullable = false)
    private BigDecimal openPrice;

    @Column(name = "high_price", precision = 18, scale = 4, nullable = false)
    private BigDecimal highPrice;

    @Column(name = "low_price", precision = 18, scale = 4, nullable = false)
    private BigDecimal lowPrice;

    @Column(name = "close_price", precision = 18, scale = 4, nullable = false)
    private BigDecimal closePrice;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public StockCandle() {
    }

    public StockCandle(String symbol, String timeframe, Long candleTime,
                       BigDecimal openPrice, BigDecimal highPrice,
                       BigDecimal lowPrice, BigDecimal closePrice) {
        this.symbol = symbol;
        this.timeframe = timeframe;
        this.candleTime = candleTime;
        this.openPrice = openPrice;
        this.highPrice = highPrice;
        this.lowPrice = lowPrice;
        this.closePrice = closePrice;
        this.createdAt = Instant.now();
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

    public BigDecimal getOpenPrice() {
        return openPrice;
    }

    public void setOpenPrice(BigDecimal openPrice) {
        this.openPrice = openPrice;
    }

    public BigDecimal getHighPrice() {
        return highPrice;
    }

    public void setHighPrice(BigDecimal highPrice) {
        this.highPrice = highPrice;
    }

    public BigDecimal getLowPrice() {
        return lowPrice;
    }

    public void setLowPrice(BigDecimal lowPrice) {
        this.lowPrice = lowPrice;
    }

    public BigDecimal getClosePrice() {
        return closePrice;
    }

    public void setClosePrice(BigDecimal closePrice) {
        this.closePrice = closePrice;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
