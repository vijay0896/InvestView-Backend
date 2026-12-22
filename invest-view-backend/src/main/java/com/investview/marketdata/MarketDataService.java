package com.investview.marketdata;

import java.util.List;

/**
 * Contract for market data synchronization and cached candle retrieval.
 */
public interface MarketDataService {

    int syncSymbol(String symbol, String timeframe);

    SyncResultResponse syncAllActiveHoldings();

    List<CandleResponse> getCandles(String symbol, String timeframe);
}
