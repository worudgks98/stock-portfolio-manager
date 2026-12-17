package com.portfolio.stockmanager.support;

import com.portfolio.stockmanager.domain.member.entity.Member;
import com.portfolio.stockmanager.domain.stock.entity.Stock;

import java.math.BigDecimal;

/** 여러 테스트에서 함께 쓰는 엔티티 생성 도우미. */
public final class Fixtures {

    public static final String SAMSUNG = "005930.KS";
    public static final String APPLE = "AAPL";

    private Fixtures() {
    }

    public static Member member(String email) {
        return Member.builder().email(email).password("encoded").name("테스트").build();
    }

    public static Stock stock(Member member, String name, String ticker,
                              String quantity, int buyPrice, int currentPrice) {
        return Stock.builder()
                .member(member)
                .stockName(name)
                .ticker(ticker)
                .quantity(new BigDecimal(quantity))
                .buyPrice(buyPrice)
                .currentPrice(currentPrice)
                .build();
    }
}
