package com.investview.stock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Fallback external search client querying Yahoo Finance Search API
 * for Indian NSE (.NS) and BSE (.BO) equities/ETFs.
 */
@Component
public class YahooStockSearchClient {

    private static final Logger log = LoggerFactory.getLogger(YahooStockSearchClient.class);
    private static final String BASE_URL = "https://query1.finance.yahoo.com";
    private static final String USER_AGENT = "Mozilla/5.0 (InvestViewBackend/1.0)";
    private static final Set<String> ALLOWED_QUOTE_TYPES = Set.of("EQUITY", "ETF");
    private static final int MAX_SYMBOL_LENGTH = 25;
    private static final int MAX_COMPANY_NAME_LENGTH = 150;

    private final RestClient restClient;

    public YahooStockSearchClient() {
        this.restClient = RestClient.builder()
                .baseUrl(BASE_URL)
                .defaultHeader("User-Agent", USER_AGENT)
                .build();
    }

    /**
     * Searches Yahoo Finance for matching Indian stocks (.NS / .BO).
     * Returns an empty list on network/upstream failures so autocomplete never breaks.
     */
    @SuppressWarnings("unchecked")
    public List<StockMaster> searchIndianStocks(String query) {
        try {
            Map<String, Object> response = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/v1/finance/search")
                            .queryParam("q", query)
                            .queryParam("quotesCount", 15)
                            .queryParam("newsCount", 0)
                            .queryParam("enableFuzzyQuery", false)
                            .build())
                    .retrieve()
                    .body(Map.class);

            if (response == null) {
                return Collections.emptyList();
            }

            List<Map<String, Object>> quotes = (List<Map<String, Object>>) response.get("quotes");
            if (quotes == null || quotes.isEmpty()) {
                return Collections.emptyList();
            }

            Map<String, StockMaster> deduplicated = new LinkedHashMap<>();
            for (Map<String, Object> quote : quotes) {
                StockMaster stock = mapQuoteToStockMaster(quote);
                if (stock != null) {
                    deduplicated.putIfAbsent(stock.getSymbol(), stock);
                }
            }

            return new ArrayList<>(deduplicated.values());
        } catch (Exception ex) {
            log.warn("Yahoo Finance fallback search failed for query='{}': {}", query, ex.getMessage());
            return Collections.emptyList();
        }
    }

    StockMaster mapQuoteToStockMaster(Map<String, Object> quote) {
        if (quote == null) {
            return null;
        }

        String rawSymbol = asString(quote.get("symbol"));
        if (rawSymbol == null || rawSymbol.isBlank()) {
            return null;
        }

        String symbol = rawSymbol.trim().toUpperCase();
        if (symbol.length() > MAX_SYMBOL_LENGTH) {
            return null;
        }

        String exchange;
        if (symbol.endsWith(".NS")) {
            exchange = "NSE";
        } else if (symbol.endsWith(".BO")) {
            exchange = "BSE";
        } else {
            return null;
        }

        String quoteType = asString(quote.get("quoteType"));
        if (quoteType != null && !ALLOWED_QUOTE_TYPES.contains(quoteType.toUpperCase())) {
            return null;
        }

        String companyName = firstNonBlank(
                asString(quote.get("longname")),
                asString(quote.get("shortname")),
                symbol
        );
        if (companyName.length() > MAX_COMPANY_NAME_LENGTH) {
            companyName = companyName.substring(0, MAX_COMPANY_NAME_LENGTH);
        }

        return new StockMaster(symbol, companyName, exchange);
    }

    private String asString(Object value) {
        return value instanceof String str ? str : null;
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return "";
    }
}
