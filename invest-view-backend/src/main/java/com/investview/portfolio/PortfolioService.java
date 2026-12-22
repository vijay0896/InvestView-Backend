package com.investview.portfolio;

import java.util.List;
import java.util.UUID;

/**
 * Contract for managing user portfolio holdings and computing aggregated OHLC charts.
 */
public interface PortfolioService {

    List<HoldingResponse> getHoldings(UUID userId);

    HoldingResponse addHolding(UUID userId, AddHoldingRequest request);

    HoldingResponse updateHolding(UUID userId, UUID holdingId, UpdateHoldingRequest request);

    void deleteHolding(UUID userId, UUID holdingId);

    PortfolioChartResponse getPortfolioChart(UUID userId, String timeframe, ChartMode mode);
}
