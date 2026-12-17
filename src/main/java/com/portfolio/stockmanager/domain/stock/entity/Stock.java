package com.portfolio.stockmanager.domain.stock.entity;

import com.portfolio.stockmanager.domain.member.entity.Member;

import com.portfolio.stockmanager.domain.stock.dto.PriceQuote;
import com.portfolio.stockmanager.global.util.Tickers;
import jakarta.persistence.*;
import lombok.*;

import org.hibernate.annotations.DynamicUpdate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name = "stock")
// 바뀐 컬럼만 저장해 시세 갱신과 매매가 서로의 값을 덮어쓰지 않게 한다
@DynamicUpdate
public class Stock {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String stockName;

    private String ticker;

    /** 보유 수량 (소수점 주식은 6자리까지) */
    @Column(precision = 19, scale = 6)
    private BigDecimal quantity;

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

    /** 보유분에 남아 있는 매수 수수료 (원). 매도할 때 수량 비율만큼 실현손익에 반영한다 */
    private Long buyFee;

    private LocalDateTime priceUpdatedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id")
    private Member member;

    public boolean isForeign() {
        return ticker != null && !Tickers.isKorean(ticker);
    }

    /** 보유 정보 직접 수정 (매매 기록은 남기지 않음) */
    public void update(String stockName, String ticker, BigDecimal quantity,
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
    public void addBuy(BigDecimal addQuantity, int price, Double rate, long fee) {

        BigDecimal oldQuantity = nullToZero(quantity);
        BigDecimal oldCost = oldQuantity.multiply(BigDecimal.valueOf(nullToZero(buyPrice)));
        BigDecimal addCost = addQuantity.multiply(BigDecimal.valueOf(price));
        BigDecimal totalCost = oldCost.add(addCost);
        BigDecimal newQuantity = oldQuantity.add(addQuantity);

        if (isForeign()) {
            if (oldQuantity.signum() == 0) {
                this.buyExchangeRate = rate;
            } else if (buyExchangeRate != null && rate != null) {
                // 매수 금액(달러) 가중 평균 환율 = 총 원화 매수금액 / 총 달러 매수금액
                double usdTotal = oldCost.doubleValue() / buyExchangeRate + addCost.doubleValue() / rate;
                this.buyExchangeRate = totalCost.doubleValue() / usdTotal;
            } else {
                this.buyExchangeRate = null;
            }
        }

        this.quantity = newQuantity;
        this.buyPrice = totalCost.divide(newQuantity, 0, RoundingMode.HALF_UP).intValueExact();
        this.buyFee = getRemainingBuyFee() + fee;
    }

    /**
     * 매도: 수량을 줄이고, 매도분에 해당하는 매수 수수료를 떼어 반환한다.
     */
    public long reduceQuantity(BigDecimal sellQuantity) {

        long totalFee = getRemainingBuyFee();
        long soldFee = BigDecimal.valueOf(totalFee)
                .multiply(sellQuantity)
                .divide(quantity, 0, RoundingMode.HALF_UP)
                .longValueExact();

        this.quantity = quantity.subtract(sellQuantity);
        this.buyFee = totalFee - soldFee;
        return soldFee;
    }

    public long getRemainingBuyFee() {
        return buyFee == null ? 0 : buyFee;
    }

    // null 값이 있는 기존 데이터에서도 NPE가 나지 않도록 0으로 취급
    public long getInvestment() {
        return amount(buyPrice);
    }

    public long getCurrentValue() {
        return amount(currentPrice);
    }

    private long amount(Integer price) {
        return nullToZero(quantity)
                .multiply(BigDecimal.valueOf(nullToZero(price)))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact();
    }

    private static BigDecimal nullToZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static int nullToZero(Integer value) {
        return value == null ? 0 : value;
    }
}
