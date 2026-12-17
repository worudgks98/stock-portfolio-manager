package com.portfolio.stockmanager.domain.stock.entity;

import com.portfolio.stockmanager.domain.stock.dto.PriceQuote;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static com.portfolio.stockmanager.support.Fixtures.APPLE;
import static com.portfolio.stockmanager.support.Fixtures.SAMSUNG;
import static com.portfolio.stockmanager.support.Fixtures.stock;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class StockTest {

    @Test
    void 추가_매수하면_평균_매수가와_수수료를_합산한다() {
        Stock stock = stock(null, "삼성전자", SAMSUNG, "10", 1000, 1000);

        stock.addBuy(new BigDecimal("30"), 2000, null, 50);
        assertThat(stock.getBuyPrice()).isEqualTo(1750);

        stock.addBuy(new BigDecimal("0.5"), 1750, null, 7);
        assertThat(stock.getQuantity()).isEqualByComparingTo("40.5");
        assertThat(stock.getBuyPrice()).isEqualTo(1750);
        assertThat(stock.getRemainingBuyFee()).isEqualTo(57);
        assertThat(stock.getBuyExchangeRate()).isNull();
    }

    @Test
    void 평균_매수가는_원_단위로_반올림한다() {
        Stock stock = stock(null, "삼성전자", SAMSUNG, "1", 1000, 1000);

        stock.addBuy(BigDecimal.ONE, 1001, null, 0);

        assertThat(stock.getBuyPrice()).isEqualTo(1001);
    }

    @Test
    void 해외_종목은_첫_매수_환율을_쓰고_이후_달러_금액으로_가중_평균한다() {
        Stock stock = stock(null, "Apple", APPLE, "0", 0, 0);

        stock.addBuy(new BigDecimal("3"), 100_000, 1000.0, 0);
        assertThat(stock.getBuyExchangeRate()).isEqualTo(1000.0);

        // $100 × 3주(1,000원) + $100 × 1주(1,400원) → 440,000원 / $400
        stock.addBuy(BigDecimal.ONE, 140_000, 1400.0, 0);
        assertThat(stock.getBuyExchangeRate()).isCloseTo(1100.0, within(1e-9));
    }

    @Test
    void 기존_매수_환율을_모르면_평균_환율도_비운다() {
        Stock stock = stock(null, "Apple", APPLE, "1", 100_000, 100_000);

        stock.addBuy(BigDecimal.ONE, 100_000, 1000.0, 0);

        assertThat(stock.getBuyExchangeRate()).isNull();
    }

    @Test
    void 나눠_팔아도_매수_수수료_합계가_보존된다() {
        Stock stock = stock(null, "삼성전자", SAMSUNG, "3", 1000, 1000);
        stock.setBuyFee(100L);

        long first = stock.reduceQuantity(BigDecimal.ONE);
        long second = stock.reduceQuantity(BigDecimal.ONE);
        long third = stock.reduceQuantity(BigDecimal.ONE);

        assertThat(first).isEqualTo(33);
        assertThat(first + second + third).isEqualTo(100);
        assertThat(stock.getQuantity()).isEqualByComparingTo("0");
        assertThat(stock.getRemainingBuyFee()).isZero();
    }

    @Test
    void 시세를_적용하면_시세_값만_바뀐다() {
        Stock stock = stock(null, "Apple", APPLE, "2", 100_000, 100_000);

        stock.applyQuote(new PriceQuote(APPLE, "USD", 140_000.6, 100.0, 1400.006));

        assertThat(stock.getCurrentPrice()).isEqualTo(140_001);
        assertThat(stock.getCurrentPriceUsd()).isEqualTo(100.0);
        assertThat(stock.getPriceUpdatedAt()).isNotNull();
        assertThat(stock.getBuyPrice()).isEqualTo(100_000);
        assertThat(stock.getQuantity()).isEqualByComparingTo("2");
    }

    @Test
    void 국내_종목으로_수정하면_환율_정보를_지운다() {
        Stock stock = stock(null, "Apple", APPLE, "2", 100_000, 100_000);
        stock.applyQuote(new PriceQuote(APPLE, "USD", 140_000, 100.0, 1400.0));

        stock.update("삼성전자", SAMSUNG, BigDecimal.TEN, 70_000, 1400.0);

        assertThat(stock.isForeign()).isFalse();
        assertThat(stock.getBuyExchangeRate()).isNull();
        assertThat(stock.getExchangeRate()).isNull();
        assertThat(stock.getCurrentPriceUsd()).isNull();
    }

    @Test
    void 값이_비어_있는_기존_데이터는_0으로_계산한다() {
        Stock stock = new Stock();

        assertThat(stock.getInvestment()).isZero();
        assertThat(stock.getCurrentValue()).isZero();
        assertThat(stock.getRemainingBuyFee()).isZero();
        assertThat(stock.isForeign()).isFalse();
    }
}
