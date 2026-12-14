package com.portfolio.stockmanager.domain.stock.entity;

import com.portfolio.stockmanager.domain.member.entity.Member;

import com.portfolio.stockmanager.domain.stock.dto.PriceQuote;
import com.portfolio.stockmanager.global.util.Tickers;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name = "stock")
public class Stock {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String stockName;

    private String ticker;

    private Integer quantity;

    /** 평균 매수가 (원) */
    private Integer buyPrice;

    /** 현재가 (원) */
    private Integer currentPrice;

    /** 해외 종목의 현재가 (달러) */
    private Double currentPriceUsd;

    /** 현재가에 적용한 USD/KRW 환율 */
    private Double exchangeRate;

    /** 해외 종목의 평균 매수 환율 */
    private Double buyExchangeRate;

    private LocalDateTime priceUpdatedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id")
    private Member member;

    public boolean isForeign() {
        return ticker != null && !Tickers.isKorean(ticker);
    }

    /** 보유 정보 직접 수정 (매매 기록은 남기지 않음) */
    public void update(String stockName, String ticker, Integer quantity,
                       Integer buyPrice, Double buyExchangeRate) {

        this.stockName = stockName;
        this.ticker = ticker;
        this.quantity = quantity;
        this.buyPrice = buyPrice;
        this.buyExchangeRate = isForeign() ? buyExchangeRate : null;

        if (!isForeign()) {
            this.currentPriceUsd = null;
            this.exchangeRate = null;
        }
    }

    public void updateCurrentPrice(Integer currentPrice){
        this.currentPrice = currentPrice;
    }

    public void applyQuote(PriceQuote quote) {
        this.currentPrice = (int) Math.round(quote.priceKrw());
        this.currentPriceUsd = quote.priceUsd();
        this.exchangeRate = quote.exchangeRate();
        this.priceUpdatedAt = LocalDateTime.now();
    }

    /**
     * 추가 매수: 수량을 합치고 평균 매수가(원)와 평균 매수 환율을 다시 계산한다.
     */
    public void addBuy(int addQuantity, int price, Double rate) {

        int oldQuantity = nullToZero(quantity);
        long oldCost = getInvestment();
        long addCost = (long) addQuantity * price;
        int newQuantity = oldQuantity + addQuantity;

        if (isForeign()) {
            if (oldQuantity == 0) {
                this.buyExchangeRate = rate;
            } else if (buyExchangeRate != null && rate != null) {
                // 매수 금액(달러) 가중 평균 환율 = 총 원화 매수금액 / 총 달러 매수금액
                double usdTotal = oldCost / buyExchangeRate + addCost / rate;
                this.buyExchangeRate = (oldCost + addCost) / usdTotal;
            } else {
                this.buyExchangeRate = null;
            }
        }

        this.quantity = newQuantity;
        this.buyPrice = (int) Math.round((double) (oldCost + addCost) / newQuantity);
    }

    public void reduceQuantity(int sellQuantity) {
        this.quantity = nullToZero(quantity) - sellQuantity;
    }

    // null 값이 있는 기존 데이터에서도 NPE가 나지 않도록 0으로 취급
    public long getInvestment() {
        return (long) nullToZero(quantity) * nullToZero(buyPrice);
    }

    public long getCurrentValue() {
        return (long) nullToZero(quantity) * nullToZero(currentPrice);
    }

    private static int nullToZero(Integer value) {
        return value == null ? 0 : value;
    }
}
