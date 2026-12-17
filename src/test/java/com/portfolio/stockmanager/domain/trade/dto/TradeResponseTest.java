package com.portfolio.stockmanager.domain.trade.dto;

import com.portfolio.stockmanager.domain.trade.entity.Trade;
import com.portfolio.stockmanager.domain.trade.entity.TradeType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class TradeResponseTest {

    @Test
    void 거래금액은_원_단위로_반올림한다() {
        assertThat(TradeResponse.from(trade("0.5", 1001)).amount()).isEqualTo(501);
    }

    @Test
    void 큰_거래금액도_넘치지_않는다() {
        assertThat(TradeResponse.from(trade("100000", 1_000_000)).amount()).isEqualTo(100_000_000_000L);
    }

    @Test
    void 수수료_기능_이전의_기록은_수수료가_비어_있다() {
        TradeResponse response = TradeResponse.from(trade("1", 1000));

        assertThat(response.fee()).isNull();
        assertThat(response.tax()).isNull();
    }

    private static Trade trade(String quantity, int price) {
        return Trade.builder().type(TradeType.BUY).quantity(new BigDecimal(quantity)).price(price).build();
    }
}
