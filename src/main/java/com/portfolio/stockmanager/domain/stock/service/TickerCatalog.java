package com.portfolio.stockmanager.domain.stock.service;

import com.portfolio.stockmanager.domain.stock.dto.TickerResponse;
import com.portfolio.stockmanager.global.util.Tickers;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * 종목명 → Yahoo Finance 티커 목록.
 * 자동완성 목록과 종목명 검색에 사용한다.
 */
@Component
public class TickerCatalog {

    private final Map<String, String> tickers = new LinkedHashMap<>();

    public TickerCatalog() {
        tickers.put("Apple", "AAPL");
        tickers.put("Nvidia", "NVDA");
        tickers.put("Tesla", "TSLA");
        tickers.put("Microsoft", "MSFT");
        tickers.put("Amazon", "AMZN");
        tickers.put("Google", "GOOGL");
        tickers.put("Meta", "META");
        tickers.put("Netflix", "NFLX");
        tickers.put("AMD", "AMD");
        tickers.put("Broadcom", "AVGO");
        tickers.put("Intel", "INTC");
        tickers.put("Qualcomm", "QCOM");
        tickers.put("Adobe", "ADBE");
        tickers.put("Salesforce", "CRM");
        tickers.put("Oracle", "ORCL");
        tickers.put("Berkshire Hathaway", "BRK-B");
        tickers.put("CocaCola", "KO");
        tickers.put("Pepsi", "PEP");
        tickers.put("Disney", "DIS");
        tickers.put("PayPal", "PYPL");
        tickers.put("TSMC", "TSM");
        tickers.put("Palantir", "PLTR");
        tickers.put("ASML", "ASML");
        tickers.put("Micron", "MU");
        tickers.put("Arm", "ARM");
        tickers.put("Uber", "UBER");
        tickers.put("Shopify", "SHOP");
        tickers.put("Coinbase", "COIN");
        tickers.put("Spotify", "SPOT");
        tickers.put("Costco", "COST");
        tickers.put("Walmart", "WMT");
        tickers.put("Nike", "NKE");
        tickers.put("McDonalds", "MCD");
        tickers.put("JPMorgan", "JPM");
        tickers.put("Visa", "V");
        tickers.put("Mastercard", "MA");
        tickers.put("Eli Lilly", "LLY");
        tickers.put("Novo Nordisk", "NVO");
        tickers.put("SPY", "SPY");
        tickers.put("QQQ", "QQQ");
        tickers.put("SOXX", "SOXX");
        tickers.put("SCHD", "SCHD");
        tickers.put("삼성전자", "005930.KS");
        tickers.put("SK하이닉스", "000660.KS");
        tickers.put("NAVER", "035420.KS");
        tickers.put("카카오", "035720.KS");
        tickers.put("LG에너지솔루션", "373220.KS");
        tickers.put("현대차", "005380.KS");
        tickers.put("기아", "000270.KS");
        tickers.put("삼성바이오로직스", "207940.KS");
        tickers.put("POSCO홀딩스", "005490.KS");
        tickers.put("KB금융", "105560.KS");
        tickers.put("신한지주", "055550.KS");
        tickers.put("하나금융지주", "086790.KS");
        tickers.put("LG화학", "051910.KS");
        tickers.put("삼성SDI", "006400.KS");
        tickers.put("LG전자", "066570.KS");
        tickers.put("현대모비스", "012330.KS");
        tickers.put("카카오뱅크", "323410.KS");
        tickers.put("카카오페이", "377300.KS");
        tickers.put("SK텔레콤", "017670.KS");
        tickers.put("KT", "030200.KS");
        tickers.put("한화에어로스페이스", "012450.KS");
        tickers.put("HD현대중공업", "329180.KS");
        tickers.put("삼성물산", "028260.KS");
        tickers.put("셀트리온", "068270.KS");
        tickers.put("두산에너빌리티", "034020.KS");
        tickers.put("크래프톤", "259960.KS");
        tickers.put("삼성생명", "032830.KS");
        tickers.put("한미반도체", "042700.KS");
        tickers.put("삼성전기", "009150.KS");
        tickers.put("에코프로비엠", "247540.KQ");
        tickers.put("에코프로", "086520.KQ");
        tickers.put("알테오젠", "196170.KQ");
        tickers.put("HLB", "028300.KQ");
    }

    public List<TickerResponse> list() {

        return tickers.entrySet().stream()
                .map(TickerCatalog::toResponse)
                .toList();
    }

    /**
     * 종목명(대소문자·공백·특수문자 무시) 또는 티커로 찾는다.
     * 예) "eli lilly", "McDonald's", "aapl"
     */
    public Optional<TickerResponse> findTicker(String query) {

        if (query == null || query.isBlank()) {
            return Optional.empty();
        }

        String trimmed = query.trim();

        String exact = tickers.get(trimmed);
        if (exact != null) {
            return Optional.of(new TickerResponse(trimmed, exact, Tickers.market(exact)));
        }

        String key = normalize(trimmed);

        for (Map.Entry<String, String> e : tickers.entrySet()) {
            if (normalize(e.getKey()).equals(key)) {
                return Optional.of(toResponse(e));
            }
        }

        return tickers.entrySet().stream()
                .filter(e -> e.getValue().equalsIgnoreCase(trimmed))
                .findFirst()
                .map(TickerCatalog::toResponse);
    }

    private static TickerResponse toResponse(Map.Entry<String, String> entry) {
        return new TickerResponse(entry.getKey(), entry.getValue(), Tickers.market(entry.getValue()));
    }

    private static String normalize(String value) {
        return value.toLowerCase(Locale.ROOT).replaceAll("[\s'’.&-]", "");
    }
}
