package com.portfolio.stockmanager.domain.stock.service;

import com.portfolio.stockmanager.domain.member.entity.Member;
import com.portfolio.stockmanager.domain.member.repository.MemberRepository;
import com.portfolio.stockmanager.domain.stock.dto.PriceQuote;
import com.portfolio.stockmanager.domain.stock.dto.SellRequest;
import com.portfolio.stockmanager.domain.stock.dto.SellResponse;
import com.portfolio.stockmanager.domain.stock.dto.StockSaveRequest;
import com.portfolio.stockmanager.domain.stock.entity.Stock;
import com.portfolio.stockmanager.domain.stock.repository.StockRepository;
import com.portfolio.stockmanager.domain.trade.entity.Trade;
import com.portfolio.stockmanager.domain.trade.repository.TradeRepository;
import com.portfolio.stockmanager.global.exception.ApiException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/** 서비스 메서드마다 실제로 커밋되도록 테스트 트랜잭션을 끄고 H2에서 실행한다. */
@DataJpaTest
@Import({StockService.class, TickerCatalog.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class StockServiceTest {

    private static final String SAMSUNG = "005930.KS";

    @Autowired StockService stockService;
    @Autowired StockRepository stockRepository;
    @Autowired TradeRepository tradeRepository;
    @Autowired MemberRepository memberRepository;
    @MockitoBean PriceService priceService;

    private Long memberId;

    @BeforeEach
    void setUp() {
        memberId = memberRepository.save(Member.builder()
                .email("test@example.com").password("x").name("테스트").build()).getId();
        when(priceService.getQuote(any())).thenReturn(Optional.empty());
    }

    @AfterEach
    void tearDown() {
        tradeRepository.deleteAll();
        stockRepository.deleteAll();
        memberRepository.deleteAll();
    }

    @Test
    void 시세_갱신_중에_매수해도_수량과_평균단가가_유지된다() {
        stockService.buy(memberId, buy(SAMSUNG, "10", 1000));

        // Yahoo 응답을 기다리는 사이에 매수가 끝난 상황
        when(priceService.getQuotes(any())).thenAnswer(invocation -> {
            stockService.buy(memberId, buy(SAMSUNG, "10", 2000));
            return Map.of(SAMSUNG, new PriceQuote(SAMSUNG, "KRW", 3000, null, null));
        });

        assertThat(stockService.refreshAllPrices()).containsExactly(memberId);

        Stock stock = onlyStock();
        assertThat(stock.getQuantity()).isEqualByComparingTo("20");
        assertThat(stock.getBuyPrice()).isEqualTo(1500);
        assertThat(stock.getCurrentPrice()).isEqualTo(3000);
    }

    @Test
    void 시세_갱신_중에_전량_매도해도_갱신이_실패하지_않는다() {
        stockService.buy(memberId, buy(SAMSUNG, "10", 1000));
        Long id = onlyStock().getId();

        when(priceService.getQuotes(any())).thenAnswer(invocation -> {
            stockService.sell(memberId, id, sell("10", 1000));
            return Map.of(SAMSUNG, new PriceQuote(SAMSUNG, "KRW", 3000, null, null));
        });

        assertThat(stockService.refreshPrices(memberId)).isZero();
        assertThat(stockRepository.findAll()).isEmpty();
    }

    @Test
    void 소수점_수량을_매매할_수_있다() {
        stockService.buy(memberId, buy(SAMSUNG, "0.1", 1000));
        stockService.buy(memberId, buy(SAMSUNG, "0.2", 4000));

        assertThat(onlyStock().getQuantity()).isEqualByComparingTo("0.3");
        assertThat(onlyStock().getBuyPrice()).isEqualTo(3000);

        SellResponse result = stockService.sell(memberId, onlyStock().getId(), sell("0.3", 4000));

        assertThat(result.realizedProfit()).isEqualTo(300);
        assertThat(stockRepository.findAll()).isEmpty();
    }

    @Test
    void 매도_수수료와_세금과_매도분의_매수_수수료를_실현손익에서_뺀다() {
        StockSaveRequest buy = buy(SAMSUNG, "10", 1000);
        buy.setFee(100L);
        stockService.buy(memberId, buy);

        SellRequest sell = sell("4", 2000);
        sell.setFee(30L);
        sell.setTax(20L);
        SellResponse first = stockService.sell(memberId, onlyStock().getId(), sell);

        assertThat(first.realizedProfit()).isEqualTo(4000 - 30 - 20 - 40);
        assertThat(onlyStock().getRemainingBuyFee()).isEqualTo(60);

        SellResponse second = stockService.sell(memberId, onlyStock().getId(), sell("6", 2000));
        assertThat(second.realizedProfit()).isEqualTo(6000 - 60);
    }

    @Test
    void 지난_거래일은_저장하고_미래_날짜는_거절한다() {
        StockSaveRequest past = buy(SAMSUNG, "1", 1000);
        past.setTradedDate(LocalDate.of(2025, 1, 2));
        stockService.buy(memberId, past);

        Trade trade = tradeRepository.findAll().get(0);
        assertThat(trade.getTradedAt()).isEqualTo(LocalDate.of(2025, 1, 2).atStartOfDay());

        StockSaveRequest future = buy(SAMSUNG, "1", 1000);
        future.setTradedDate(LocalDate.now().plusDays(2));
        assertThatThrownBy(() -> stockService.buy(memberId, future)).isInstanceOf(ApiException.class);
    }

    @Test
    void 보유_수량보다_많이_팔_수_없다() {
        stockService.buy(memberId, buy(SAMSUNG, "0.5", 1000));

        assertThatThrownBy(() -> stockService.sell(memberId, onlyStock().getId(), sell("0.500001", 1000)))
                .hasMessageContaining("0.5주");
    }

    @Test
    void 해외_종목은_달러_금액으로_가중해_평균_환율을_구한다() {
        StockSaveRequest first = buy("AAPL", "1", 100_000);
        first.setBuyExchangeRate(1000.0);
        StockSaveRequest second = buy("AAPL", "1", 150_000);
        second.setBuyExchangeRate(1500.0);
        stockService.buy(memberId, first);
        stockService.buy(memberId, second);

        // $100씩 두 번, 총 25만원 → 평균 환율 1250원
        assertThat(onlyStock().getBuyExchangeRate()).isCloseTo(1250.0, within(0.001));
        assertThat(onlyStock().getBuyPrice()).isEqualTo(125_000);
    }

    private Stock onlyStock() {
        assertThat(stockRepository.findAll()).hasSize(1);
        return stockRepository.findAll().get(0);
    }

    private static StockSaveRequest buy(String ticker, String quantity, int price) {
        StockSaveRequest request = new StockSaveRequest();
        request.setStockName(ticker);
        request.setTicker(ticker);
        request.setQuantity(new BigDecimal(quantity));
        request.setBuyPrice(price);
        return request;
    }

    private static SellRequest sell(String quantity, int price) {
        SellRequest request = new SellRequest();
        request.setQuantity(new BigDecimal(quantity));
        request.setPrice(price);
        return request;
    }
}
