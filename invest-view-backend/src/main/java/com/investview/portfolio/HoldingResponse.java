package com.investview.portfolio;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Response DTO representing a single portfolio holding with derived invested value and P&L.
 */
public record HoldingResponse(
        UUID id,
        String symbol,
        String companyName,
        String exchange,
        BigDecimal quantity,
        BigDecimal avgBuyPrice,
        BigDecimal investedAmount,
        BigDecimal currentPrice,
        BigDecimal currentValue,
        BigDecimal profit,
        BigDecimal returnPercentage,
        LocalDate buyDate,
        Instant createdAt,
        Instant updatedAt
) {
}
