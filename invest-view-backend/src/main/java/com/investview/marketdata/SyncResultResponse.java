package com.investview.marketdata;

import java.util.Map;

/**
 * Summary returned after a manual or scheduled Yahoo Finance sync.
 */
public record SyncResultResponse(
        int symbolsProcessed,
        int totalCandlesUpserted,
        Map<String, String> errors
) {
}
