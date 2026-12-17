package com.portfolio.stockmanager.domain.trade.dto;

import com.portfolio.stockmanager.domain.trade.entity.Trade;
import com.portfolio.stockmanager.domain.trade.entity.TradeType;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

public record TradeResponse(
        Long id,
        String stockName,
        String ticker,
        TradeType type,
        BigDecimal quantity,
        int price,
        Double priceUsd,
        Double exchangeRate,
        long amount,
        Long fee,
        Long tax,
        Long realizedProfit,
        LocalDateTime tradedAt
) {

    public static TradeResponse from(Trade trade) {
        return new TradeResponse(
                trade.getId(),
                trade.getStockName(),
                trade.getTicker(),
                trade.getType(),
                trade.getQuantity(),
                trade.getPrice(),
                trade.getPriceUsd(),
                trade.getExchangeRate(),
                trade.getQuantity()
                        .multiply(BigDecimal.valueOf(trade.getPrice()))
                        .setScale(0, RoundingMode.HALF_UP)
                        .longValueExact(),
                trade.getFee(),
                trade.getTax(),
                trade.getRealizedProfit(),
                trade.getTradedAt()
        );
    }
}
