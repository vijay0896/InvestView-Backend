package com.investview.portfolio;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Response DTO representing a single portfolio holding with derived invested amount.
 */
public record HoldingResponse(
        UUID id,
        String symbol,
        String companyName,
        String exchange,
        BigDecimal quantity,
        BigDecimal avgBuyPrice,
        BigDecimal investedAmount,
        LocalDate buyDate,
        Instant createdAt,
        Instant updatedAt
) {
}
