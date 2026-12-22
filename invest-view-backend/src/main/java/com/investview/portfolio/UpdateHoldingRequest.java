package com.investview.portfolio;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Request payload for updating an existing stock holding.
 */
public record UpdateHoldingRequest(
        @NotNull(message = "Quantity is required")
        @DecimalMin(value = "0.0001", message = "Quantity must be greater than 0")
        BigDecimal quantity,

        @NotNull(message = "Average buy price is required")
        @DecimalMin(value = "0.01", message = "Average buy price must be greater than 0")
        BigDecimal avgBuyPrice,

        LocalDate buyDate
) {
}
