package com.investview.portfolio;

import java.math.BigDecimal;
import java.util.List;

/**
 * Summary response DTO for GET /api/v1/portfolio/holdings containing
 * portfolio-level totals alongside the individual holdings list.
 */
public record PortfolioHoldingsResponse(
        int totalHoldings,
        BigDecimal totalInvestedAmount,
        BigDecimal totalCurrentValue,
        BigDecimal totalProfit,
        BigDecimal returnPercentage,
        List<HoldingResponse> holdings
) {
}
