package com.portfolio.stockmanager.global.util;

import java.util.regex.Pattern;

public final class Tickers {

    // Yahoo 티커 형식만 허용 (URL 경로 조작 방지)
    private static final Pattern VALID = Pattern.compile("^[A-Za-z0-9.=^-]{1,20}$");

    private Tickers() {
    }

    public static boolean isValid(String ticker) {
        return ticker != null && VALID.matcher(ticker).matches();
    }

    /** 코스피(.KS)·코스닥(.KQ)은 원화, 그 외는 달러 종목으로 본다. */
    public static boolean isKorean(String ticker) {
        return ticker != null && (ticker.endsWith(".KS") || ticker.endsWith(".KQ"));
    }

    public static String market(String ticker) {
        if (ticker.endsWith(".KS")) return "KOSPI";
        if (ticker.endsWith(".KQ")) return "KOSDAQ";
        return "US";
    }

    public static String currency(String ticker) {
        return isKorean(ticker) ? "KRW" : "USD";
    }
}
