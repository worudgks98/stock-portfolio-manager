package com.portfolio.stockmanager.global.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class TickersTest {

    @ParameterizedTest
    @CsvSource({"005930.KS, KOSPI, KRW", "086520.KQ, KOSDAQ, KRW", "AAPL, US, USD", "BRK-B, US, USD"})
    void 티커로_시장과_통화를_구분한다(String ticker, String market, String currency) {
        assertThat(Tickers.market(ticker)).isEqualTo(market);
        assertThat(Tickers.currency(ticker)).isEqualTo(currency);
        assertThat(Tickers.isValid(ticker)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "A/B", "../x", "A B", "A?x=1", "삼성전자", "ABCDEFGHIJKLMNOPQRSTU"})
    void URL을_조작할_수_있는_티커는_거절한다(String ticker) {
        assertThat(Tickers.isValid(ticker)).isFalse();
    }

    @Test
    void null은_유효하지_않다() {
        assertThat(Tickers.isValid(null)).isFalse();
        assertThat(Tickers.isKorean(null)).isFalse();
    }
}
