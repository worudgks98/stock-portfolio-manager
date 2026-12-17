package com.portfolio.stockmanager.domain.stock.service;

import com.portfolio.stockmanager.domain.stock.dto.TickerResponse;
import com.portfolio.stockmanager.global.util.Tickers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class TickerCatalogTest {

    private final TickerCatalog catalog = new TickerCatalog();

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '"', value = {
            "Apple|AAPL", "\" apple \"|AAPL", "aapl|AAPL", "eli lilly|LLY",
            "McDonald's|MCD", "Coca-Cola|KO", "brk-b|BRK-B", "에코프로|086520.KQ"
    })
    void 대소문자_공백_특수문자를_무시하고_이름이나_티커로_찾는다(String query, String ticker) {
        assertThat(catalog.findTicker(query)).map(TickerResponse::ticker).contains(ticker);
    }

    @Test
    void 찾은_종목은_등록된_이름과_시장을_반환한다() {
        assertThat(catalog.findTicker("aapl")).contains(new TickerResponse("Apple", "AAPL", "US"));
        assertThat(catalog.findTicker("에코프로")).contains(new TickerResponse("에코프로", "086520.KQ", "KOSDAQ"));
    }

    @Test
    void 없거나_빈_검색어는_찾지_않는다() {
        assertThat(catalog.findTicker("없는종목")).isEmpty();
        assertThat(catalog.findTicker(" ")).isEmpty();
        assertThat(catalog.findTicker(null)).isEmpty();
    }

    @Test
    void 등록된_티커는_모두_형식이_올바르고_중복되지_않는다() {
        assertThat(catalog.list()).isNotEmpty()
                .allMatch(t -> Tickers.isValid(t.ticker()))
                .extracting(TickerResponse::ticker).doesNotHaveDuplicates();
    }
}
