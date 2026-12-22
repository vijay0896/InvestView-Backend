package com.investview.marketdata;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

/**
 * Repository for cached OHLC candles in stock_candles.
 */
public interface StockCandleRepository extends JpaRepository<StockCandle, StockCandleId> {

    List<StockCandle> findBySymbolAndTimeframeOrderByCandleTimeAsc(String symbol, String timeframe);

    List<StockCandle> findBySymbolInAndTimeframeOrderByCandleTimeAsc(Collection<String> symbols, String timeframe);

    @Query("""
            SELECT c FROM StockCandle c
            WHERE c.symbol IN :symbols
              AND c.candleTime = (
                  SELECT MAX(c2.candleTime) FROM StockCandle c2 WHERE c2.symbol = c.symbol
              )
            """)
    List<StockCandle> findLatestCandlesBySymbolIn(@Param("symbols") Collection<String> symbols);
}
