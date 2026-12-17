package com.portfolio.stockmanager.domain.stock.service;

import com.portfolio.stockmanager.domain.stock.dto.PriceQuote;
import com.portfolio.stockmanager.domain.stock.dto.TickerResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.RequestMatcher;
import org.springframework.web.client.RestTemplate;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/** Yahoo 응답을 흉내 내어 외부 호출 없이 검증한다. 요청은 등록한 순서대로 정확히 한 번씩 나가야 한다. */
class PriceServiceTest {

    private final PriceService priceService = new PriceService();
    private MockRestServiceServer yahoo;

    @BeforeEach
    void setUp() {
        RestTemplate restTemplate = (RestTemplate) ReflectionTestUtils.getField(priceService, "restTemplate");
        yahoo = MockRestServiceServer.bindTo(restTemplate).build();
    }

    @AfterEach
    void verifyRequests() {
        yahoo.verify();
    }

    @Test
    void 국내_종목은_원화_가격을_그대로_쓴다() {
        chart("005930.KS", "KRW", "EQUITY", 70000);

        assertThat(priceService.getQuote("005930.KS"))
                .contains(new PriceQuote("005930.KS", "KRW", 70000, null, null));
    }

    @Test
    void 해외_종목은_환율을_곱해_원화로_환산한다() {
        chart("AAPL", "USD", "EQUITY", 100);
        chart("KRW=X", "KRW", "CURRENCY", 1400);

        assertThat(priceService.getQuote("AAPL"))
                .contains(new PriceQuote("AAPL", "USD", 140000, 100.0, 1400.0));
    }

    @Test
    void 환율을_못_구하면_해외_종목_시세는_비어_있다() {
        chart("AAPL", "USD", "EQUITY", 100);
        notFound("KRW=X");

        assertThat(priceService.getQuote("AAPL")).isEmpty();
    }

    @Test
    void 달러가_아닌_해외_종목은_달러로_계산하지_않는다() {
        chart("7203.T", "JPY", "EQUITY", 3000);

        assertThat(priceService.getQuote("7203.T")).isEmpty();
    }

    @Test
    void 티커_형식이_잘못되면_외부로_요청하지_않는다() {
        assertThat(priceService.getQuote("../evil")).isEmpty();
        assertThat(priceService.getQuote(null)).isEmpty();
    }

    @Test
    void 가격이_없는_응답은_비어_있다() {
        respond("/chart/FORD", "{\"chart\":{\"result\":[{\"meta\":{\"symbol\":\"FORD\"}}]}}");

        assertThat(priceService.getQuote("FORD")).isEmpty();
    }

    @Test
    void 여러_종목을_조회할_때_환율은_한_번만_가져오고_실패한_종목은_뺀다() {
        chart("KRW=X", "KRW", "CURRENCY", 1400);
        chart("AAPL", "USD", "EQUITY", 100);
        notFound("FAIL");
        chart("MSFT", "USD", "EQUITY", 200);

        Map<String, PriceQuote> quotes = priceService.getQuotes(List.of("AAPL", "FAIL", "MSFT"));

        assertThat(quotes).containsOnlyKeys("AAPL", "MSFT");
        assertThat(quotes.get("MSFT").priceKrw()).isEqualTo(280000);
    }

    @Test
    void 종목코드는_코스피에_없으면_코스닥에서_찾는다() {
        notFound("086520.KS");
        chart("086520.KQ", "KRW", "EQUITY", 70000);

        assertThat(priceService.findTicker("086520"))
                .contains(new TickerResponse("086520.KQ 이름", "086520.KQ", "KOSDAQ"));
    }

    @Test
    void 대문자는_티커로_먼저_조회한다() {
        chart("SBUX", "USD", "EQUITY", 100);

        assertThat(priceService.findTicker("SBUX")).map(TickerResponse::ticker).contains("SBUX");
    }

    @Test
    void 이름으로_검색하면_지원하지_않는_상품과_거래소는_건너뛴다() {
        search("starbucks", 10, "FUTURE:SSBUX=F", "EQUITY:SBUX.NE", "EQUITY:SBUX");
        chart("SBUX", "USD", "EQUITY", 100);

        assertThat(priceService.findTicker("starbucks")).map(TickerResponse::ticker).contains("SBUX");
    }

    @Test
    void 검색_결과가_비면_다른_URL로_한_번_더_찾는다() {
        search("starbucks", 10);
        search("starbucks", 11, "EQUITY:SBUX");
        chart("SBUX", "USD", "EQUITY", 100);

        assertThat(priceService.findTicker("starbucks")).map(TickerResponse::ticker).contains("SBUX");
    }

    @Test
    void 지수는_종목으로_찾지_않는다() {
        chart("^GSPC", "USD", "INDEX", 7000);
        search("^GSPC", 10);
        search("^GSPC", 11);

        assertThat(priceService.findTicker("^GSPC")).isEmpty();
    }

    private void chart(String ticker, String currency, String type, double price) {
        respond("/chart/" + ticker, """
                {"chart":{"result":[{"meta":{"currency":"%s","instrumentType":"%s",
                "regularMarketPrice":%s,"shortName":"%s 이름"}}]}}""".formatted(currency, type, price, ticker));
    }

    private void search(String query, int count, String... results) {
        String quotes = Arrays.stream(results)
                .map(r -> r.split(":"))
                .map(r -> "{\"quoteType\":\"%s\",\"symbol\":\"%s\"}".formatted(r[0], r[1]))
                .collect(Collectors.joining(","));
        respond("/search?q=" + query + "&quotesCount=" + count + "&newsCount=0", "{\"quotes\":[" + quotes + "]}");
    }

    private void respond(String urlEnd, String body) {
        yahoo.expect(urlEndsWith(urlEnd)).andRespond(withSuccess(body, MediaType.APPLICATION_JSON));
    }

    private void notFound(String ticker) {
        yahoo.expect(urlEndsWith("/chart/" + ticker)).andRespond(withStatus(HttpStatus.NOT_FOUND));
    }

    // URL 인코딩을 푼 주소로 비교한다
    private static RequestMatcher urlEndsWith(String expected) {
        return request -> {
            String query = request.getURI().getQuery();
            assertThat(request.getURI().getPath() + (query == null ? "" : "?" + query)).endsWith(expected);
        };
    }
}
