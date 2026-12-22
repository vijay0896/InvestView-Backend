package com.investview.stock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Implementation of StockService with Hybrid Search:
 * 1. Searches local stocks_master table first (fast autocomplete).
 * 2. On DB miss (query length >= 2), queries Yahoo Finance for matching .NS/.BO stocks,
 *    auto-saves new records into stocks_master, and returns them immediately.
 */
@Service
public class StockServiceImpl implements StockService {

    private static final Logger log = LoggerFactory.getLogger(StockServiceImpl.class);
    private static final int MIN_FALLBACK_QUERY_LENGTH = 2;

    private final StockMasterRepository stockMasterRepository;
    private final YahooStockSearchClient yahooStockSearchClient;

    public StockServiceImpl(StockMasterRepository stockMasterRepository,
                            YahooStockSearchClient yahooStockSearchClient) {
        this.stockMasterRepository = stockMasterRepository;
        this.yahooStockSearchClient = yahooStockSearchClient;
    }

    @Override
    @Transactional
    public List<StockResponse> searchStocks(String query) {
        // Agar query empty ya whitespace ho, toh saare active stocks return karo
        if (query == null || query.trim().isEmpty()) {
            return stockMasterRepository.findAll().stream()
                    .filter(StockMaster::getIsActive)
                    .map(StockResponse::fromEntity)
                    .toList();
        }

        String trimmedQuery = query.trim();

        // 1. Pehle local stocks_master table me search karo
        List<StockMaster> dbResults = stockMasterRepository.searchStocks(trimmedQuery);
        if (!dbResults.isEmpty()) {
            return dbResults.stream()
                    .map(StockResponse::fromEntity)
                    .toList();
        }

        // 1-character queries par external API call avoid karo
        if (trimmedQuery.length() < MIN_FALLBACK_QUERY_LENGTH) {
            return List.of();
        }

        // 2. DB miss -> Yahoo Finance se matching .NS / .BO stocks fetch karo
        List<StockMaster> externalResults = yahooStockSearchClient.searchIndianStocks(trimmedQuery);
        if (externalResults.isEmpty()) {
            return List.of();
        }

        // 3. Sirf naye symbols ko stocks_master me auto-save karo (duplicate avoid)
        List<String> fetchedSymbols = externalResults.stream()
                .map(StockMaster::getSymbol)
                .toList();
        Set<String> existingSymbols = stockMasterRepository.findAllById(fetchedSymbols).stream()
                .map(StockMaster::getSymbol)
                .collect(Collectors.toSet());

        List<StockMaster> newStocks = externalResults.stream()
                .filter(stock -> !existingSymbols.contains(stock.getSymbol()))
                .toList();

        if (!newStocks.isEmpty()) {
            stockMasterRepository.saveAll(newStocks);
            log.info("Hybrid search auto-saved {} new stocks for query='{}'", newStocks.size(), trimmedQuery);
        }

        return externalResults.stream()
                .map(StockResponse::fromEntity)
                .toList();
    }
}
