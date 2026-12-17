package com.portfolio.stockmanager.domain.stock.dto;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static com.portfolio.stockmanager.support.Validation.messages;
import static org.assertj.core.api.Assertions.assertThat;

class SellRequestTest {

    @Test
    void 수수료와_세금은_비워도_된다() {
        assertThat(messages(request("0.5", 1000))).isEmpty();
    }

    @Test
    void 수량과_매도가는_0보다_커야_한다() {
        assertThat(messages(request("0", 0))).containsExactlyInAnyOrder(
                "매도 수량은 0보다 커야 합니다.", "매도가는 0보다 커야 합니다.");
    }

    @Test
    void 음수_수수료와_세금은_거절한다() {
        SellRequest request = request("1", 1000);
        request.setFee(-1L);
        request.setTax(-1L);

        assertThat(messages(request)).containsExactlyInAnyOrder(
                "수수료는 0 이상이어야 합니다.", "세금은 0 이상이어야 합니다.");
    }

    @Test
    void 필수값이_없으면_거절한다() {
        assertThat(messages(new SellRequest())).containsExactlyInAnyOrder(
                "매도 수량을 입력하세요.", "매도가를 입력하세요.");
    }

    private static SellRequest request(String quantity, int price) {
        SellRequest request = new SellRequest();
        request.setQuantity(new BigDecimal(quantity));
        request.setPrice(price);
        return request;
    }
}
