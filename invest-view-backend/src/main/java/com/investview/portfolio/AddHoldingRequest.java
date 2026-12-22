package com.investview.portfolio;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Request payload for adding a new stock holding.
 */
public record AddHoldingRequest(
        @NotBlank(message = "Stock symbol is required")
        @Size(max = 25, message = "Symbol must not exceed 25 characters")
        String symbol,

        @NotNull(message = "Quantity is required")
        @DecimalMin(value = "0.0001", message = "Quantity must be greater than 0")
        BigDecimal quantity,

        @NotNull(message = "Average buy price is required")
        @DecimalMin(value = "0.01", message = "Average buy price must be greater than 0")
        BigDecimal avgBuyPrice,

        LocalDate buyDate
) {
}
