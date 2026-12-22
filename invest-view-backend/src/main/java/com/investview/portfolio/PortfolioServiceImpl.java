package com.investview.portfolio;

import com.investview.common.config.CacheConfig;
import com.investview.common.exception.BusinessException;
import com.investview.marketdata.MarketDataServiceImpl;
import com.investview.marketdata.StockCandle;
import com.investview.marketdata.StockCandleRepository;
import com.investview.stock.StockMaster;
import com.investview.stock.StockMasterRepository;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Implements portfolio holdings CRUD and synthetic-ETF OHLC candlestick aggregation.
 */
@Service
public class PortfolioServiceImpl implements PortfolioService {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final int PRICE_SCALE = 4;

    private final PortfolioHoldingRepository holdingRepository;
    private final StockMasterRepository stockMasterRepository;
    private final StockCandleRepository candleRepository;
    private final CacheManager cacheManager;

    public PortfolioServiceImpl(PortfolioHoldingRepository holdingRepository,
                                StockMasterRepository stockMasterRepository,
                                StockCandleRepository candleRepository,
                                CacheManager cacheManager) {
        this.holdingRepository = holdingRepository;
        this.stockMasterRepository = stockMasterRepository;
        this.candleRepository = candleRepository;
        this.cacheManager = cacheManager;
    }

    @Override
    @Transactional(readOnly = true)
    public PortfolioHoldingsResponse getHoldings(UUID userId) {
        List<PortfolioHolding> holdings = holdingRepository.findByUserIdOrderByCreatedAtDesc(userId);
        if (holdings.isEmpty()) {
            BigDecimal zero = BigDecimal.ZERO.setScale(PRICE_SCALE, RoundingMode.HALF_UP);
            return new PortfolioHoldingsResponse(0, zero, zero, zero, zero, Collections.emptyList());
        }

        List<String> symbols = holdings.stream().map(PortfolioHolding::getSymbol).distinct().toList();
        Map<String, StockMaster> stockMap = stockMasterRepository.findAllById(symbols).stream()
                .collect(Collectors.toMap(StockMaster::getSymbol, Function.identity()));

        Map<String, BigDecimal> latestPriceBySymbol = candleRepository.findLatestCandlesBySymbolIn(symbols).stream()
                .collect(Collectors.toMap(
                        StockCandle::getSymbol,
                        StockCandle::getClosePrice,
                        (existing, replacement) -> existing
                ));

        List<HoldingResponse> holdingResponses = holdings.stream()
                .map(holding -> toResponse(
                        holding,
                        stockMap.get(holding.getSymbol()),
                        latestPriceBySymbol.get(holding.getSymbol())
                ))
                .toList();

        BigDecimal totalInvested = holdingResponses.stream()
                .map(HoldingResponse::investedAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(PRICE_SCALE, RoundingMode.HALF_UP);

        BigDecimal totalCurrentValue = holdingResponses.stream()
                .map(HoldingResponse::currentValue)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(PRICE_SCALE, RoundingMode.HALF_UP);

        BigDecimal totalProfit = totalCurrentValue.subtract(totalInvested)
                .setScale(PRICE_SCALE, RoundingMode.HALF_UP);

        BigDecimal returnPercentage = totalInvested.compareTo(BigDecimal.ZERO) > 0
                ? toReturnPercent(totalCurrentValue, totalInvested)
                : BigDecimal.ZERO.setScale(PRICE_SCALE, RoundingMode.HALF_UP);

        return new PortfolioHoldingsResponse(
                holdingResponses.size(),
                totalInvested,
                totalCurrentValue,
                totalProfit,
                returnPercentage,
                holdingResponses
        );
    }

    @Override
    @Transactional
    public HoldingResponse addHolding(UUID userId, AddHoldingRequest request) {
        String symbol = request.symbol().trim().toUpperCase();

        StockMaster stock = stockMasterRepository.findById(symbol)
                .orElseThrow(() -> new BusinessException(
                        "Stock symbol not found in master list: " + symbol,
                        HttpStatus.NOT_FOUND
                ));

        if (holdingRepository.existsByUserIdAndSymbol(userId, symbol)) {
            throw new BusinessException(
                    "Holding already exists for symbol: " + symbol + ". Use PUT to update it.",
                    HttpStatus.CONFLICT
            );
        }

        PortfolioHolding holding = new PortfolioHolding(
                userId,
                symbol,
                request.quantity(),
                request.avgBuyPrice(),
                request.buyDate()
        );
        PortfolioHolding saved = holdingRepository.save(holding);
        evictUserCharts(userId);
        return toResponse(saved, stock, findLatestClosePrice(symbol));
    }

    @Override
    @Transactional
    public HoldingResponse updateHolding(UUID userId, UUID holdingId, UpdateHoldingRequest request) {
        PortfolioHolding holding = holdingRepository.findByIdAndUserId(holdingId, userId)
                .orElseThrow(() -> new BusinessException("Holding not found", HttpStatus.NOT_FOUND));

        holding.setQuantity(request.quantity());
        holding.setAvgBuyPrice(request.avgBuyPrice());
        holding.setBuyDate(request.buyDate());

        PortfolioHolding updated = holdingRepository.save(holding);
        StockMaster stock = stockMasterRepository.findById(updated.getSymbol()).orElse(null);
        evictUserCharts(userId);
        return toResponse(updated, stock, findLatestClosePrice(updated.getSymbol()));
    }

    @Override
    @Transactional
    public void deleteHolding(UUID userId, UUID holdingId) {
        PortfolioHolding holding = holdingRepository.findByIdAndUserId(holdingId, userId)
                .orElseThrow(() -> new BusinessException("Holding not found", HttpStatus.NOT_FOUND));

        holdingRepository.delete(holding);
        evictUserCharts(userId);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(
            value = CacheConfig.PORTFOLIO_CHARTS_CACHE,
            key = "#userId.toString() + ':' + #timeframe + ':' + #mode.name()"
    )
    public PortfolioChartResponse getPortfolioChart(UUID userId, String timeframe, ChartMode mode) {
        MarketDataServiceImpl.validateTimeframe(timeframe);

        List<PortfolioHolding> holdings = holdingRepository.findByUserIdOrderByCreatedAtDesc(userId);
        if (holdings.isEmpty()) {
            return new PortfolioChartResponse(timeframe, mode, BigDecimal.ZERO, 0, Collections.emptyList());
        }

        BigDecimal totalInvested = holdings.stream()
                .map(h -> h.getQuantity().multiply(h.getAvgBuyPrice()))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(PRICE_SCALE, RoundingMode.HALF_UP);

        List<String> symbols = holdings.stream().map(PortfolioHolding::getSymbol).distinct().toList();
        List<StockCandle> allCandles = candleRepository
                .findBySymbolInAndTimeframeOrderByCandleTimeAsc(symbols, timeframe);

        if (allCandles.isEmpty()) {
            return new PortfolioChartResponse(timeframe, mode, totalInvested, holdings.size(), Collections.emptyList());
        }

        // Index candles by symbol -> (timestamp -> StockCandle) and collect sorted timestamps
        Map<String, Map<Long, StockCandle>> candlesBySymbol = new HashMap<>();
        TreeSet<Long> timeline = new TreeSet<>();
        for (StockCandle candle : allCandles) {
            candlesBySymbol
                    .computeIfAbsent(candle.getSymbol(), k -> new HashMap<>())
                    .put(candle.getCandleTime(), candle);
            timeline.add(candle.getCandleTime());
        }

        // Track last known close per symbol to forward-fill gaps without dipping portfolio value to zero
        Map<String, BigDecimal> lastCloseBySymbol = new HashMap<>();
        List<OhlcCandleResponse> aggregatedCandles = new ArrayList<>(timeline.size());

        for (Long timestamp : timeline) {
            BigDecimal open = BigDecimal.ZERO;
            BigDecimal high = BigDecimal.ZERO;
            BigDecimal low = BigDecimal.ZERO;
            BigDecimal close = BigDecimal.ZERO;
            boolean hasAnyCandleData = false;

            for (PortfolioHolding holding : holdings) {
                Map<Long, StockCandle> symbolCandles = candlesBySymbol.get(holding.getSymbol());
                StockCandle candle = symbolCandles != null ? symbolCandles.get(timestamp) : null;
                BigDecimal qty = holding.getQuantity();

                if (candle != null) {
                    hasAnyCandleData = true;
                    open = open.add(candle.getOpenPrice().multiply(qty));
                    high = high.add(candle.getHighPrice().multiply(qty));
                    low = low.add(candle.getLowPrice().multiply(qty));
                    close = close.add(candle.getClosePrice().multiply(qty));
                    lastCloseBySymbol.put(holding.getSymbol(), candle.getClosePrice());
                } else {
                    BigDecimal fallbackPrice = lastCloseBySymbol.get(holding.getSymbol());
                    if (fallbackPrice != null) {
                        BigDecimal fallbackValue = fallbackPrice.multiply(qty);
                        open = open.add(fallbackValue);
                        high = high.add(fallbackValue);
                        low = low.add(fallbackValue);
                        close = close.add(fallbackValue);
                    }
                }
            }

            if (!hasAnyCandleData) {
                continue;
            }

            if (mode == ChartMode.PERCENT && totalInvested.compareTo(BigDecimal.ZERO) > 0) {
                open = toReturnPercent(open, totalInvested);
                high = toReturnPercent(high, totalInvested);
                low = toReturnPercent(low, totalInvested);
                close = toReturnPercent(close, totalInvested);
            } else {
                open = open.setScale(PRICE_SCALE, RoundingMode.HALF_UP);
                high = high.setScale(PRICE_SCALE, RoundingMode.HALF_UP);
                low = low.setScale(PRICE_SCALE, RoundingMode.HALF_UP);
                close = close.setScale(PRICE_SCALE, RoundingMode.HALF_UP);
            }

            aggregatedCandles.add(new OhlcCandleResponse(timestamp, open, high, low, close));
        }

        return new PortfolioChartResponse(timeframe, mode, totalInvested, holdings.size(), aggregatedCandles);
    }

    private BigDecimal findLatestClosePrice(String symbol) {
        return candleRepository.findLatestCandlesBySymbolIn(List.of(symbol)).stream()
                .findFirst()
                .map(StockCandle::getClosePrice)
                .orElse(null);
    }

    private BigDecimal toReturnPercent(BigDecimal value, BigDecimal totalInvested) {
        return value.subtract(totalInvested)
                .divide(totalInvested, 6, RoundingMode.HALF_UP)
                .multiply(HUNDRED)
                .setScale(PRICE_SCALE, RoundingMode.HALF_UP);
    }

    private HoldingResponse toResponse(PortfolioHolding holding, StockMaster stock, BigDecimal latestPrice) {
        BigDecimal invested = holding.getQuantity()
                .multiply(holding.getAvgBuyPrice())
                .setScale(PRICE_SCALE, RoundingMode.HALF_UP);

        BigDecimal effectivePrice = (latestPrice != null ? latestPrice : holding.getAvgBuyPrice())
                .setScale(PRICE_SCALE, RoundingMode.HALF_UP);

        BigDecimal currentValue = holding.getQuantity()
                .multiply(effectivePrice)
                .setScale(PRICE_SCALE, RoundingMode.HALF_UP);

        BigDecimal profit = currentValue.subtract(invested)
                .setScale(PRICE_SCALE, RoundingMode.HALF_UP);

        BigDecimal returnPercentage = invested.compareTo(BigDecimal.ZERO) > 0
                ? toReturnPercent(currentValue, invested)
                : BigDecimal.ZERO.setScale(PRICE_SCALE, RoundingMode.HALF_UP);

        return new HoldingResponse(
                holding.getId(),
                holding.getSymbol(),
                stock != null ? stock.getCompanyName() : holding.getSymbol(),
                stock != null ? stock.getExchange() : "NSE",
                holding.getQuantity(),
                holding.getAvgBuyPrice(),
                invested,
                effectivePrice,
                currentValue,
                profit,
                returnPercentage,
                holding.getBuyDate(),
                holding.getCreatedAt(),
                holding.getUpdatedAt()
        );
    }

    private void evictUserCharts(UUID userId) {
        Cache cache = cacheManager.getCache(CacheConfig.PORTFOLIO_CHARTS_CACHE);
        if (cache == null) {
            return;
        }
        String prefix = userId.toString() + ":";
        for (String timeframe : MarketDataServiceImpl.SUPPORTED_TIMEFRAMES) {
            for (ChartMode mode : ChartMode.values()) {
                cache.evict(prefix + timeframe + ":" + mode.name());
            }
        }
    }
}
