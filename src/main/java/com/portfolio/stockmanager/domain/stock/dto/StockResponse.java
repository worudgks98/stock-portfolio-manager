package com.portfolio.stockmanager.domain.stock.dto;

import com.portfolio.stockmanager.domain.stock.entity.Stock;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
public class StockResponse {

    private Long id;
    private String stockName;
    private String ticker;
    private String currency;
    private BigDecimal quantity;
    private Integer buyPrice;
    private Integer currentPrice;

    /** 보유분의 누적 매수 수수료 (원) */
    private Long buyFee;

    private Long investment;
    private Long currentValue;
    private Long profit;
    private Double profitRate;

    // 해외 종목 전용 (국내 종목은 null)
    private Double buyPriceUsd;
    private Double currentPriceUsd;
    private Double buyExchangeRate;
    private Double exchangeRate;
    /** 주가 변동으로 인한 손익 (원) */
    private Long priceProfit;
    /** 환율 변동으로 인한 손익 (원) */
    private Long fxProfit;

    private LocalDateTime priceUpdatedAt;

    public StockResponse(Stock stock){
        this.id = stock.getId();
        this.stockName = stock.getStockName();
        this.ticker = stock.getTicker();
        this.currency = stock.isForeign() ? "USD" : "KRW";
        this.quantity = stock.getQuantity();
        this.buyPrice = stock.getBuyPrice();
        this.currentPrice = stock.getCurrentPrice();
        this.priceUpdatedAt = stock.getPriceUpdatedAt();

        this.buyFee = stock.getRemainingBuyFee();
        this.investment = stock.getInvestment();
        this.currentValue = stock.getCurrentValue();
        this.profit = currentValue - investment;

        if(investment != 0){
            this.profitRate = (double)profit/investment*100;
        }else{
            this.profitRate = 0.0;
        }

        if (stock.isForeign()) {
            this.currentPriceUsd = stock.getCurrentPriceUsd();
            this.exchangeRate = stock.getExchangeRate();
            this.buyExchangeRate = stock.getBuyExchangeRate();
            splitForeignProfit(stock);
        }
    }

    /*
     * 원화 손익 = 수량 × (현재가$ × 현재환율 − 매수가$ × 매수환율)
     *          = 수량 × (현재가$ − 매수가$) × 매수환율      ← 주가 효과
     *          + 수량 × 현재가$ × (현재환율 − 매수환율)     ← 환율 효과
     */
    private void splitForeignProfit(Stock stock) {

        Double buyRate = stock.getBuyExchangeRate();
        Double nowRate = stock.getExchangeRate();
        Double nowUsd = stock.getCurrentPriceUsd();

        if (buyRate == null || buyRate == 0 || stock.getBuyPrice() == null) {
            return;
        }

        this.buyPriceUsd = stock.getBuyPrice() / buyRate;

        if (nowRate == null || nowUsd == null || quantity == null) {
            return;
        }

        double shares = quantity.doubleValue();
        this.priceProfit = Math.round(shares * (nowUsd - buyPriceUsd) * buyRate);
        this.fxProfit = Math.round(shares * nowUsd * (nowRate - buyRate));
    }
}
