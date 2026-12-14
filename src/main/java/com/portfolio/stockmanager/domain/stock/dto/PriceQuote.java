package com.portfolio.stockmanager.domain.stock.dto;

/**
 * 현재가 조회 결과.
 * priceKrw는 항상 원화 기준. 해외 종목이면 priceUsd와 적용 환율도 함께 담는다.
 */
public record PriceQuote(
        String ticker,
        String currency,
        double priceKrw,
        Double priceUsd,
        Double exchangeRate
) {
}
