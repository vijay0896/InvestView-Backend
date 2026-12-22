package com.investview.marketdata;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalTime;
import java.time.ZoneId;

/**
 * Centralized background scheduler running every 15 minutes during Indian market hours
 * (09:15 AM - 03:30 PM IST, Monday-Friday) to avoid Yahoo Finance rate limits.
 */
@Component
public class MarketDataSyncScheduler {

    private static final Logger log = LoggerFactory.getLogger(MarketDataSyncScheduler.class);
    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    private static final LocalTime MARKET_OPEN = LocalTime.of(9, 15);
    private static final LocalTime MARKET_CLOSE = LocalTime.of(15, 30);

    private final MarketDataService marketDataService;

    public MarketDataSyncScheduler(MarketDataService marketDataService) {
        this.marketDataService = marketDataService;
    }

    @Scheduled(cron = "0 */15 9-15 * * MON-FRI", zone = "Asia/Kolkata")
    public void scheduledMarketSync() {
        LocalTime nowIst = LocalTime.now(IST);
        if (nowIst.isBefore(MARKET_OPEN) || nowIst.isAfter(MARKET_CLOSE)) {
            log.debug("Skipping scheduled sync outside NSE/BSE hours: {} IST", nowIst);
            return;
        }

        log.info("Starting scheduled market data sync at {} IST", nowIst);
        SyncResultResponse result = marketDataService.syncAllActiveHoldings();
        log.info("Scheduled sync finished: {} symbols, {} candles upserted, {} errors",
                result.symbolsProcessed(), result.totalCandlesUpserted(), result.errors().size());
    }
}
