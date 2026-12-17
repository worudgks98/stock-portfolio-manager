package com.portfolio.stockmanager.domain.stock.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.portfolio.stockmanager.domain.stock.dto.PriceQuote;
import com.portfolio.stockmanager.domain.stock.dto.TickerResponse;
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
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Yahoo Finance 시세 조회.
 */
@Service
public class PriceService {

    private static final Logger log = LoggerFactory.getLogger(PriceService.class);

    private static final String YAHOO_CHART_URL =
            "https://query1.finance.yahoo.com/v8/finance/chart/{ticker}";
    private static final String YAHOO_SEARCH_URL =
            "https://query1.finance.yahoo.com/v1/finance/search?q={query}&quotesCount={count}&newsCount=0";

    /** 한국 종목코드 (예: 005930, 0126Z0) */
    private static final Pattern KOREAN_CODE = Pattern.compile("^[0-9][0-9A-Z]{5}$");
    private static final Set<String> STOCK_TYPES = Set.of("EQUITY", "ETF");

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

    /**
     * 목록에 없는 종목을 Yahoo에서 찾는다.
     * 6자리 종목코드 → 코스피·코스닥, 대문자 티커 → 그대로 조회, 그 외 → 이름 검색.
     */
    public Optional<TickerResponse> findTicker(String query) {

        if (query == null || query.isBlank()) {
            return Optional.empty();
        }

        String text = query.trim();
        String upper = text.toUpperCase(Locale.ROOT);

        if (KOREAN_CODE.matcher(upper).matches()) {
            return lookup(upper + ".KS").or(() -> lookup(upper + ".KQ"));
        }
        if (Tickers.isKorean(upper)) {
            return lookup(upper);
        }
        // "FORD"는 티커, "Ford"는 회사 이름으로 본다
        if (text.equals(upper)) {
            return lookup(upper).or(() -> searchByName(text));
        }
        return searchByName(text).or(() -> lookup(upper));
    }

    private Optional<TickerResponse> lookup(String ticker) {

        if (!Tickers.isValid(ticker)) {
            return Optional.empty();
        }

        JsonNode meta = fetchMeta(ticker);
        if (meta == null
                || !STOCK_TYPES.contains(meta.path("instrumentType").asText())
                || !hasExpectedCurrency(ticker, meta)) {
            return Optional.empty();
        }

        String name = meta.path("shortName").asText(meta.path("longName").asText(ticker));
        return Optional.of(new TickerResponse(name, ticker, Tickers.market(ticker)));
    }

    // Yahoo가 빈 결과를 주고 그 응답이 CDN에 몇 분간 캐시될 때가 있다.
    // 같은 URL로는 계속 빈 결과가 오므로 개수를 바꿔(다른 캐시 키) 한 번 더 찾는다.
    private Optional<TickerResponse> searchByName(String name) {
        return searchOnce(name, 10).or(() -> searchOnce(name, 11));
    }

    private Optional<TickerResponse> searchOnce(String name, int count) {

        try {
            JsonNode quotes = get(YAHOO_SEARCH_URL, name, count).path("quotes");

            for (JsonNode item : quotes) {

                String ticker = item.path("symbol").asText();

                // 점이 붙은 티커는 한국(.KS, .KQ)을 빼면 원화·달러가 아닌 해외 거래소
                if (STOCK_TYPES.contains(item.path("quoteType").asText())
                        && (Tickers.isKorean(ticker) || !ticker.contains("."))) {
                    Optional<TickerResponse> found = lookup(ticker);
                    if (found.isPresent()) {
                        return found;
                    }
                }
            }

            log.warn("종목 검색 결과 없음 : {} (Yahoo 결과 {}건)", name, quotes.size());
        } catch (Exception e) {
            log.warn("종목 검색 실패 : {} ({})", name, e.getMessage());
        }

        return Optional.empty();
    }

    private Optional<PriceQuote> quote(String ticker, Double knownRate) {

        if (!Tickers.isValid(ticker)) {
            return Optional.empty();
        }

        JsonNode meta = fetchMeta(ticker);
        if (meta == null) {
            return Optional.empty();
        }
        if (!hasExpectedCurrency(ticker, meta)) {
            log.warn("지원하지 않는 통화 : {} ({})", ticker, meta.path("currency").asText());
            return Optional.empty();
        }

        double price = meta.path("regularMarketPrice").asDouble();

        if (Tickers.isKorean(ticker)) {
            return Optional.of(new PriceQuote(ticker, "KRW", price, null, null));
        }

        Double rate = knownRate != null ? knownRate : getUsdKrwRate();
        if (rate == null) {
            return Optional.empty();
        }

        return Optional.of(new PriceQuote(ticker, "USD", price * rate, price, rate));
    }

    private static boolean hasExpectedCurrency(String ticker, JsonNode meta) {
        return Tickers.currency(ticker).equals(meta.path("currency").asText());
    }

    private Double fetchMarketPrice(String ticker) {
        JsonNode meta = fetchMeta(ticker);
        return meta == null ? null : meta.path("regularMarketPrice").asDouble();
    }

    private JsonNode get(String url, Object... variables) throws Exception {

        HttpHeaders headers = new HttpHeaders();
        headers.set("User-Agent", "Mozilla/5.0");

        ResponseEntity<String> response = restTemplate.exchange(
                url, HttpMethod.GET, new HttpEntity<>(headers), String.class, variables);

        return mapper.readTree(response.getBody());
    }

    // 실패하거나 가격이 없으면 null
    private JsonNode fetchMeta(String ticker) {

        try {

            JsonNode meta = get(YAHOO_CHART_URL, ticker)
                    .path("chart")
                    .path("result")
                    .path(0)
                    .path("meta");

            if (!meta.path("regularMarketPrice").isNumber()) {
                log.warn("가격 정보 없음 : {}", ticker);
                return null;
            }

            return meta;

        } catch (Exception e) {

            log.warn("가격 조회 실패 : {} ({})", ticker, e.getMessage());
            return null;
        }
    }
}
