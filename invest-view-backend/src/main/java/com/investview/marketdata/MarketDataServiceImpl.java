package com.investview.marketdata;

import com.investview.common.config.CacheConfig;
import com.investview.common.exception.BusinessException;
import com.investview.portfolio.PortfolioHoldingRepository;
import com.investview.stock.StockMasterRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Service responsible for syncing OHLC candles from Yahoo Finance into MySQL
 * and serving cached candles without hitting external APIs per user request.
 */
@Service
public class MarketDataServiceImpl implements MarketDataService {

    private static final Logger log = LoggerFactory.getLogger(MarketDataServiceImpl.class);
    public static final Set<String> SUPPORTED_TIMEFRAMES = Set.of("15m", "1h", "1d");
    private static final List<String> SYNC_TIMEFRAMES = List.of("15m", "1d");

    private final YahooFinanceClient yahooFinanceClient;
    private final StockCandleRepository candleRepository;
    private final StockMasterRepository stockMasterRepository;
    private final PortfolioHoldingRepository holdingRepository;

    public MarketDataServiceImpl(YahooFinanceClient yahooFinanceClient,
                                 StockCandleRepository candleRepository,
                                 StockMasterRepository stockMasterRepository,
                                 PortfolioHoldingRepository holdingRepository) {
        this.yahooFinanceClient = yahooFinanceClient;
        this.candleRepository = candleRepository;
        this.stockMasterRepository = stockMasterRepository;
        this.holdingRepository = holdingRepository;
    }

    @Override
    @Transactional
    @CacheEvict(value = CacheConfig.PORTFOLIO_CHARTS_CACHE, allEntries = true)
    public int syncSymbol(String symbol, String timeframe) {
        String normalizedSymbol = normalizeSymbol(symbol);
        validateTimeframe(timeframe);

        if (!stockMasterRepository.existsById(normalizedSymbol)) {
            throw new BusinessException("Stock symbol not found in master list: " + normalizedSymbol, HttpStatus.NOT_FOUND);
        }

        List<StockCandle> candles = yahooFinanceClient.fetchCandles(normalizedSymbol, timeframe);
        if (candles.isEmpty()) {
            log.info("No candles returned from Yahoo Finance for symbol={}, timeframe={}", normalizedSymbol, timeframe);
            return 0;
        }

        candleRepository.saveAll(candles);
        log.info("Upserted {} candles for symbol={}, timeframe={}", candles.size(), normalizedSymbol, timeframe);
        return candles.size();
    }

    @Override
    @Transactional
    @CacheEvict(value = CacheConfig.PORTFOLIO_CHARTS_CACHE, allEntries = true)
    public SyncResultResponse syncAllActiveHoldings() {
        List<String> distinctSymbols = holdingRepository.findDistinctSymbols();
        int totalUpserted = 0;
        Map<String, String> errors = new LinkedHashMap<>();

        for (String symbol : distinctSymbols) {
            for (String timeframe : SYNC_TIMEFRAMES) {
                try {
                    List<StockCandle> candles = yahooFinanceClient.fetchCandles(symbol, timeframe);
                    if (!candles.isEmpty()) {
                        candleRepository.saveAll(candles);
                        totalUpserted += candles.size();
                    }
                } catch (Exception ex) {
                    String key = symbol + ":" + timeframe;
                    log.error("Failed to sync market data for {}: {}", key, ex.getMessage());
                    errors.put(key, ex.getMessage());
                }
            }
        }

        return new SyncResultResponse(distinctSymbols.size(), totalUpserted, errors);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CandleResponse> getCandles(String symbol, String timeframe) {
        String normalizedSymbol = normalizeSymbol(symbol);
        validateTimeframe(timeframe);

        return candleRepository.findBySymbolAndTimeframeOrderByCandleTimeAsc(normalizedSymbol, timeframe)
                .stream()
                .map(CandleResponse::fromEntity)
                .toList();
    }

    public static void validateTimeframe(String timeframe) {
        if (timeframe == null || !SUPPORTED_TIMEFRAMES.contains(timeframe)) {
            throw new BusinessException(
                    "Unsupported timeframe '" + timeframe + "'. Allowed values: 15m, 1h, 1d",
                    HttpStatus.BAD_REQUEST
            );
        }
    }

    private String normalizeSymbol(String symbol) {
        if (symbol == null || symbol.isBlank()) {
            throw new BusinessException("Stock symbol is required", HttpStatus.BAD_REQUEST);
        }
        return symbol.trim().toUpperCase();
    }
}
