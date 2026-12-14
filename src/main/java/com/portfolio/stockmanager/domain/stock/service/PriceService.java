package com.portfolio.stockmanager.domain.stock.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.portfolio.stockmanager.domain.stock.dto.PriceQuote;
import com.portfolio.stockmanager.global.util.Tickers;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Yahoo Finance 시세 조회.
 */
@Service
public class PriceService {

    private static final Logger log = LoggerFactory.getLogger(PriceService.class);

    private static final String YAHOO_CHART_URL =
            "https://query1.finance.yahoo.com/v8/finance/chart/";

    private final RestTemplate restTemplate;
    private final ObjectMapper mapper = new ObjectMapper();

    public PriceService() {
        // 응답이 없을 때 스케줄러가 멈추지 않도록 타임아웃 설정
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5_000);
        factory.setReadTimeout(10_000);
        this.restTemplate = new RestTemplate(factory);
    }

    public Double getUsdKrwRate() {
        return fetchMarketPrice("KRW=X");
    }

    public Optional<PriceQuote> getQuote(String ticker) {
        return quote(ticker, null);
    }

    /** 여러 종목을 한 번에 조회. 환율은 한 번만 가져온다. 실패한 종목은 결과에서 빠진다. */
    public Map<String, PriceQuote> getQuotes(Collection<String> tickers) {

        Map<String, PriceQuote> result = new HashMap<>();
        Double rate = null;
        boolean rateFetched = false;

        for (String ticker : tickers) {

            if (!Tickers.isKorean(ticker)) {
                if (!rateFetched) {
                    rate = getUsdKrwRate();
                    rateFetched = true;
                }
                if (rate == null) {
                    continue;
                }
            }

            quote(ticker, rate).ifPresent(q -> result.put(ticker, q));
        }

        return result;
    }

    private Optional<PriceQuote> quote(String ticker, Double knownRate) {

        if (!Tickers.isValid(ticker)) {
            return Optional.empty();
        }

        Double price = fetchMarketPrice(ticker);
        if (price == null) {
            return Optional.empty();
        }

        if (Tickers.isKorean(ticker)) {
            return Optional.of(new PriceQuote(ticker, "KRW", price, null, null));
        }

        Double rate = knownRate != null ? knownRate : getUsdKrwRate();
        if (rate == null) {
            return Optional.empty();
        }

        return Optional.of(new PriceQuote(ticker, "USD", price * rate, price, rate));
    }

    // 실패하거나 값이 없으면 null
    private Double fetchMarketPrice(String ticker) {

        try {

            HttpHeaders headers = new HttpHeaders();
            headers.set("User-Agent", "Mozilla/5.0");

            ResponseEntity<String> response =
                    restTemplate.exchange(
                            YAHOO_CHART_URL + ticker,
                            HttpMethod.GET,
                            new HttpEntity<>(headers),
                            String.class
                    );

            JsonNode price = mapper.readTree(response.getBody())
                    .path("chart")
                    .path("result")
                    .path(0)
                    .path("meta")
                    .path("regularMarketPrice");

            if (!price.isNumber()) {
                log.warn("가격 정보 없음 : {}", ticker);
                return null;
            }

            return price.asDouble();

        } catch (Exception e) {

            log.warn("가격 조회 실패 : {} ({})", ticker, e.getMessage());
            return null;
        }
    }
}
