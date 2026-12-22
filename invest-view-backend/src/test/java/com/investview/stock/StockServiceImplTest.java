package com.investview.stock;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StockServiceImplTest {

    @Mock
    private StockMasterRepository stockMasterRepository;

    @Mock
    private YahooStockSearchClient yahooStockSearchClient;

    private StockServiceImpl stockService;

    @BeforeEach
    void setUp() {
        stockService = new StockServiceImpl(stockMasterRepository, yahooStockSearchClient);
    }

    @Test
    void searchStocks_returnsDbResultsWithoutCallingYahoo() {
        StockMaster reliance = new StockMaster("RELIANCE.NS", "Reliance Industries Ltd", "NSE");
        when(stockMasterRepository.searchStocks("rel")).thenReturn(List.of(reliance));

        List<StockResponse> results = stockService.searchStocks("rel");

        assertThat(results).hasSize(1);
        assertThat(results.get(0).symbol()).isEqualTo("RELIANCE.NS");
        verify(yahooStockSearchClient, never()).searchIndianStocks(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void searchStocks_fallsBackToYahooAndAutoSavesOnDbMiss() {
        StockMaster zomato = new StockMaster("ETERNAL.NS", "Eternal Limited", "NSE");
        StockMaster zomatoBse = new StockMaster("ETERNAL.BO", "Eternal Limited", "BSE");

        when(stockMasterRepository.searchStocks("eternal")).thenReturn(List.of());
        when(yahooStockSearchClient.searchIndianStocks("eternal")).thenReturn(List.of(zomato, zomatoBse));
        when(stockMasterRepository.findAllById(List.of("ETERNAL.NS", "ETERNAL.BO"))).thenReturn(List.of());

        List<StockResponse> results = stockService.searchStocks("eternal");

        assertThat(results).hasSize(2);
        assertThat(results).extracting(StockResponse::symbol)
                .containsExactly("ETERNAL.NS", "ETERNAL.BO");
        verify(stockMasterRepository).saveAll(List.of(zomato, zomatoBse));
    }

    @Test
    void searchStocks_skipsExternalFallbackForSingleCharacterQuery() {
        when(stockMasterRepository.searchStocks("z")).thenReturn(List.of());

        List<StockResponse> results = stockService.searchStocks("z");

        assertThat(results).isEmpty();
        verify(yahooStockSearchClient, never()).searchIndianStocks(org.mockito.ArgumentMatchers.anyString());
        verify(stockMasterRepository, never()).saveAll(anyList());
    }
}
