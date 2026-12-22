package com.investview.portfolio;

import com.investview.common.config.CacheConfig;
import com.investview.common.exception.BusinessException;
import com.investview.marketdata.StockCandle;
import com.investview.marketdata.StockCandleRepository;
import com.investview.stock.StockMaster;
import com.investview.stock.StockMasterRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PortfolioServiceImplTest {

    @Mock
    private PortfolioHoldingRepository holdingRepository;

    @Mock
    private StockMasterRepository stockMasterRepository;

    @Mock
    private StockCandleRepository candleRepository;

    private PortfolioServiceImpl portfolioService;

    @BeforeEach
    void setUp() {
        ConcurrentMapCacheManager cacheManager = new ConcurrentMapCacheManager(CacheConfig.PORTFOLIO_CHARTS_CACHE);
        portfolioService = new PortfolioServiceImpl(
                holdingRepository,
                stockMasterRepository,
                candleRepository,
                cacheManager
        );
    }

    @Test
    void getHoldings_computesPortfolioTotalsAndPerHoldingPnl() {
        UUID userId = UUID.randomUUID();
        PortfolioHolding reliance = new PortfolioHolding(
                userId, "RELIANCE.NS", new BigDecimal("10"), new BigDecimal("2000"), null
        );
        PortfolioHolding tcs = new PortfolioHolding(
                userId, "TCS.NS", new BigDecimal("5"), new BigDecimal("4000"), null
        );
        // Invested: RELIANCE = 20,000, TCS = 20,000 => Total Invested = 40,000
        // Latest candle only for RELIANCE at 2,200 => Current Value = 22,000 (+2,000)
        // TCS has no candle yet => falls back to avgBuyPrice 4,000 => Current Value = 20,000 (0)
        // Total Current = 42,000, Total Profit = 2,000, Return % = 5.0000%
        StockCandle latestRel = new StockCandle("RELIANCE.NS", "15m", 1700000900L,
                new BigDecimal("2150"), new BigDecimal("2220"), new BigDecimal("2140"), new BigDecimal("2200"));

        when(holdingRepository.findByUserIdOrderByCreatedAtDesc(userId)).thenReturn(List.of(reliance, tcs));
        when(stockMasterRepository.findAllById(List.of("RELIANCE.NS", "TCS.NS"))).thenReturn(List.of(
                new StockMaster("RELIANCE.NS", "Reliance Industries Ltd", "NSE"),
                new StockMaster("TCS.NS", "Tata Consultancy Services", "NSE")
        ));
        when(candleRepository.findLatestCandlesBySymbolIn(List.of("RELIANCE.NS", "TCS.NS")))
                .thenReturn(List.of(latestRel));

        PortfolioHoldingsResponse response = portfolioService.getHoldings(userId);

        assertThat(response.totalHoldings()).isEqualTo(2);
        assertThat(response.totalInvestedAmount()).isEqualByComparingTo("40000.0000");
        assertThat(response.totalCurrentValue()).isEqualByComparingTo("42000.0000");
        assertThat(response.totalProfit()).isEqualByComparingTo("2000.0000");
        assertThat(response.returnPercentage()).isEqualByComparingTo("5.0000");
        assertThat(response.holdings()).hasSize(2);
        assertThat(response.holdings().get(0).profit()).isEqualByComparingTo("2000.0000");
        assertThat(response.holdings().get(0).returnPercentage()).isEqualByComparingTo("10.0000");
        assertThat(response.holdings().get(1).profit()).isEqualByComparingTo("0.0000");
    }

    @Test
    void addHolding_succeedsAndComputesInvestedAmount() {
        UUID userId = UUID.randomUUID();
        StockMaster stock = new StockMaster("RELIANCE.NS", "Reliance Industries Ltd", "NSE");
        AddHoldingRequest request = new AddHoldingRequest(
                "reliance.ns",
                new BigDecimal("10"),
                new BigDecimal("2500.00"),
                LocalDate.of(2026, 1, 15)
        );

        when(stockMasterRepository.findById("RELIANCE.NS")).thenReturn(Optional.of(stock));
        when(holdingRepository.existsByUserIdAndSymbol(userId, "RELIANCE.NS")).thenReturn(false);
        when(holdingRepository.save(any(PortfolioHolding.class))).thenAnswer(inv -> inv.getArgument(0));
        when(candleRepository.findLatestCandlesBySymbolIn(List.of("RELIANCE.NS"))).thenReturn(List.of());

        HoldingResponse response = portfolioService.addHolding(userId, request);

        assertThat(response.symbol()).isEqualTo("RELIANCE.NS");
        assertThat(response.companyName()).isEqualTo("Reliance Industries Ltd");
        assertThat(response.investedAmount()).isEqualByComparingTo("25000.0000");
        assertThat(response.currentValue()).isEqualByComparingTo("25000.0000");
        assertThat(response.profit()).isEqualByComparingTo("0.0000");
    }

    @Test
    void addHolding_throwsConflictWhenDuplicate() {
        UUID userId = UUID.randomUUID();
        when(stockMasterRepository.findById("TCS.NS"))
                .thenReturn(Optional.of(new StockMaster("TCS.NS", "Tata Consultancy Services", "NSE")));
        when(holdingRepository.existsByUserIdAndSymbol(userId, "TCS.NS")).thenReturn(true);

        AddHoldingRequest request = new AddHoldingRequest("TCS.NS", BigDecimal.ONE, new BigDecimal("3500"), null);

        assertThatThrownBy(() -> portfolioService.addHolding(userId, request))
                .isInstanceOf(BusinessException.class)
                .extracting("status")
                .isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void getPortfolioChart_aggregatesValueAndPercentModesWithForwardFill() {
        UUID userId = UUID.randomUUID();
        PortfolioHolding reliance = new PortfolioHolding(
                userId, "RELIANCE.NS", new BigDecimal("2"), new BigDecimal("1000"), null
        );
        PortfolioHolding tcs = new PortfolioHolding(
                userId, "TCS.NS", new BigDecimal("1"), new BigDecimal("3000"), null
        );
        // Total invested = 2*1000 + 1*3000 = 5000

        long t1 = 1700000000L;
        long t2 = 1700000900L;

        StockCandle relT1 = new StockCandle("RELIANCE.NS", "15m", t1,
                new BigDecimal("1000"), new BigDecimal("1100"), new BigDecimal("950"), new BigDecimal("1050"));
        StockCandle tcsT1 = new StockCandle("TCS.NS", "15m", t1,
                new BigDecimal("3000"), new BigDecimal("3200"), new BigDecimal("2900"), new BigDecimal("3100"));
        // Only RELIANCE has candle at t2; TCS should forward-fill using t1 close (3100)
        StockCandle relT2 = new StockCandle("RELIANCE.NS", "15m", t2,
                new BigDecimal("1050"), new BigDecimal("1200"), new BigDecimal("1020"), new BigDecimal("1150"));

        when(holdingRepository.findByUserIdOrderByCreatedAtDesc(userId)).thenReturn(List.of(reliance, tcs));
        when(candleRepository.findBySymbolInAndTimeframeOrderByCandleTimeAsc(
                List.of("RELIANCE.NS", "TCS.NS"), "15m"
        )).thenReturn(List.of(relT1, tcsT1, relT2));

        // Check VALUE mode
        PortfolioChartResponse valueChart = portfolioService.getPortfolioChart(userId, "15m", ChartMode.VALUE);
        assertThat(valueChart.totalInvested()).isEqualByComparingTo("5000.0000");
        assertThat(valueChart.candles()).hasSize(2);
        // t1 close = 2*1050 + 1*3100 = 5200
        assertThat(valueChart.candles().get(0).close()).isEqualByComparingTo("5200.0000");
        // t2 close = 2*1150 + 1*3100 (forward-filled) = 5400
        assertThat(valueChart.candles().get(1).close()).isEqualByComparingTo("5400.0000");

        // Check PERCENT mode
        PortfolioChartResponse percentChart = portfolioService.getPortfolioChart(userId, "15m", ChartMode.PERCENT);
        // t1 close return = (5200 - 5000) / 5000 * 100 = 4%
        assertThat(percentChart.candles().get(0).close()).isEqualByComparingTo("4.0000");
        // t2 close return = (5400 - 5000) / 5000 * 100 = 8%
        assertThat(percentChart.candles().get(1).close()).isEqualByComparingTo("8.0000");
    }
}
