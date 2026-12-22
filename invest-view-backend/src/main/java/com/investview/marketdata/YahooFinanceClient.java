package com.investview.marketdata;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * HTTP client for Yahoo Finance Chart API using Spring RestClient.
 * Never called directly by user page loads — invoked only by background sync or manual sync APIs.
 */
@Component
public class YahooFinanceClient {

    private static final Logger log = LoggerFactory.getLogger(YahooFinanceClient.class);
    private static final String BASE_URL = "https://query1.finance.yahoo.com";
    private static final String USER_AGENT = "Mozilla/5.0 (InvestViewBackend/1.0)";

    private final RestClient restClient;

    public YahooFinanceClient() {
        this.restClient = RestClient.builder()
                .baseUrl(BASE_URL)
                .defaultHeader("User-Agent", USER_AGENT)
                .build();
    }

    /**
     * Fetches OHLC candles for a symbol and timeframe (e.g. "15m", "1h", "1d").
     */
    @SuppressWarnings("unchecked")
    public List<StockCandle> fetchCandles(String symbol, String timeframe) {
        String range = resolveRange(timeframe);
        log.debug("Fetching Yahoo Finance candles for symbol={}, interval={}, range={}", symbol, timeframe, range);

        Map<String, Object> response = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/v8/finance/chart/{symbol}")
                        .queryParam("interval", timeframe)
                        .queryParam("range", range)
                        .build(symbol))
                .retrieve()
                .body(Map.class);

        if (response == null) {
            return Collections.emptyList();
        }

        Map<String, Object> chart = (Map<String, Object>) response.get("chart");
        if (chart == null) {
            return Collections.emptyList();
        }

        List<Map<String, Object>> results = (List<Map<String, Object>>) chart.get("result");
        if (results == null || results.isEmpty()) {
            return Collections.emptyList();
        }

        Map<String, Object> firstResult = results.get(0);
        List<Number> timestamps = (List<Number>) firstResult.get("timestamp");
        Map<String, Object> indicators = (Map<String, Object>) firstResult.get("indicators");
        if (timestamps == null || indicators == null) {
            return Collections.emptyList();
        }

        List<Map<String, Object>> quotes = (List<Map<String, Object>>) indicators.get("quote");
        if (quotes == null || quotes.isEmpty()) {
            return Collections.emptyList();
        }

        Map<String, Object> quote = quotes.get(0);
        List<Number> opens = (List<Number>) quote.get("open");
        List<Number> highs = (List<Number>) quote.get("high");
        List<Number> lows = (List<Number>) quote.get("low");
        List<Number> closes = (List<Number>) quote.get("close");

        if (opens == null || highs == null || lows == null || closes == null) {
            return Collections.emptyList();
        }

        List<StockCandle> candles = new ArrayList<>();
        int size = timestamps.size();
        for (int i = 0; i < size; i++) {
            Number open = safeGet(opens, i);
            Number high = safeGet(highs, i);
            Number low = safeGet(lows, i);
            Number close = safeGet(closes, i);
            Number ts = safeGet(timestamps, i);

            if (ts == null || open == null || high == null || low == null || close == null) {
                continue;
            }

            candles.add(new StockCandle(
                    symbol,
                    timeframe,
                    ts.longValue(),
                    toPrice(open),
                    toPrice(high),
                    toPrice(low),
                    toPrice(close)
            ));
        }
        return candles;
    }

    private String resolveRange(String timeframe) {
        return switch (timeframe) {
            case "15m" -> "5d";
            case "1h" -> "1mo";
            case "1d" -> "6mo";
            default -> "5d";
        };
    }

    private Number safeGet(List<Number> list, int index) {
        return index < list.size() ? list.get(index) : null;
    }

    private BigDecimal toPrice(Number value) {
        return BigDecimal.valueOf(value.doubleValue()).setScale(4, RoundingMode.HALF_UP);
    }
}
