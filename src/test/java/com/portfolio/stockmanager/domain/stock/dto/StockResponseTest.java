package com.portfolio.stockmanager.domain.stock.dto;

import com.portfolio.stockmanager.domain.stock.entity.Stock;
import org.junit.jupiter.api.Test;

import static com.portfolio.stockmanager.support.Fixtures.APPLE;
import static com.portfolio.stockmanager.support.Fixtures.SAMSUNG;
import static com.portfolio.stockmanager.support.Fixtures.stock;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class StockResponseTest {

    @Test
    void 국내_종목의_손익과_수익률을_계산한다() {
        StockResponse response = new StockResponse(stock(null, "삼성전자", SAMSUNG, "10", 1000, 1250));

        assertThat(response.getCurrency()).isEqualTo("KRW");
        assertThat(response.getInvestment()).isEqualTo(10_000);
        assertThat(response.getCurrentValue()).isEqualTo(12_500);
        assertThat(response.getProfit()).isEqualTo(2_500);
        assertThat(response.getProfitRate()).isCloseTo(25.0, within(1e-9));
        assertThat(response.getPriceProfit()).isNull();
        assertThat(response.getFxProfit()).isNull();
    }

    @Test
    void 해외_종목의_손익을_주가와_환율_효과로_나눈다() {
        // $100 × 1,000원에 2주 사서 현재 $110 × 1,200원
        StockResponse response = new StockResponse(foreignStock(1000.0));

        assertThat(response.getCurrency()).isEqualTo("USD");
        assertThat(response.getBuyPriceUsd()).isCloseTo(100.0, within(1e-9));
        assertThat(response.getPriceProfit()).isEqualTo(20_000);
        assertThat(response.getFxProfit()).isEqualTo(44_000);
        assertThat(response.getPriceProfit() + response.getFxProfit()).isEqualTo(response.getProfit());
    }

    @Test
    void 매수_환율이_없는_기존_데이터는_손익을_나누지_않는다() {
        StockResponse response = new StockResponse(foreignStock(null));

        assertThat(response.getProfit()).isEqualTo(64_000);
        assertThat(response.getBuyPriceUsd()).isNull();
        assertThat(response.getPriceProfit()).isNull();
    }

    @Test
    void 투자금액이_0이면_수익률은_0이다() {
        assertThat(new StockResponse(stock(null, "삼성전자", SAMSUNG, "0", 0, 1000)).getProfitRate()).isZero();
    }

    private static Stock foreignStock(Double buyRate) {
        Stock stock = stock(null, "Apple", APPLE, "2", 100_000, 132_000);
        stock.setBuyExchangeRate(buyRate);
        stock.setCurrentPriceUsd(110.0);
        stock.setExchangeRate(1200.0);
        return stock;
    }
}
