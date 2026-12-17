package com.portfolio.stockmanager.domain.stock.dto;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static com.portfolio.stockmanager.support.Validation.messages;
import static org.assertj.core.api.Assertions.assertThat;

class StockSaveRequestTest {

    @ParameterizedTest
    @ValueSource(strings = {"1", "0.000001", "999999999999.999999"})
    void 소수점_6자리까지의_양수_수량은_통과한다(String quantity) {
        assertThat(messages(request(quantity))).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1"})
    void 수량은_0보다_커야_한다(String quantity) {
        assertThat(messages(request(quantity))).containsExactly("수량은 0보다 커야 합니다.");
    }

    @Test
    void 소수점_7자리_수량은_거절한다() {
        assertThat(messages(request("0.0000001")))
                .containsExactly("수량은 소수점 6자리까지 입력할 수 있습니다.");
    }

    @Test
    void 매수가와_환율은_양수_수수료는_0_이상이어야_한다() {
        StockSaveRequest request = request("1");
        request.setBuyPrice(0);
        request.setBuyExchangeRate(0.0);
        request.setFee(-1L);

        assertThat(messages(request)).containsExactlyInAnyOrder(
                "매수가는 0보다 커야 합니다.", "환율이 올바르지 않습니다.", "수수료는 0 이상이어야 합니다.");
    }

    @Test
    void 필수값이_없으면_거절한다() {
        assertThat(messages(new StockSaveRequest())).containsExactlyInAnyOrder(
                "종목명을 입력하세요.", "등록된 종목명을 입력해 티커를 조회하세요.",
                "수량을 입력하세요.", "매수가를 입력하세요.");
    }

    private static StockSaveRequest request(String quantity) {
        StockSaveRequest request = new StockSaveRequest();
        request.setStockName("삼성전자");
        request.setTicker("005930.KS");
        request.setQuantity(new BigDecimal(quantity));
        request.setBuyPrice(1000);
        return request;
    }
}
