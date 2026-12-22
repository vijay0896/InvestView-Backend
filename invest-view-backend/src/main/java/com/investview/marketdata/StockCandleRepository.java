package com.investview.marketdata;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

/**
 * Repository for cached OHLC candles in stock_candles.
 */
public interface StockCandleRepository extends JpaRepository<StockCandle, StockCandleId> {

    List<StockCandle> findBySymbolAndTimeframeOrderByCandleTimeAsc(String symbol, String timeframe);

    List<StockCandle> findBySymbolInAndTimeframeOrderByCandleTimeAsc(Collection<String> symbols, String timeframe);
}
