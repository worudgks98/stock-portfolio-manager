package com.portfolio.stockmanager.dto;

import com.portfolio.stockmanager.entity.Trade;
import com.portfolio.stockmanager.entity.TradeType;

import java.time.LocalDateTime;

public record TradeResponse(
        Long id,
        String stockName,
        String ticker,
        TradeType type,
        int quantity,
        int price,
        Double priceUsd,
        Double exchangeRate,
        long amount,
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
                (long) trade.getQuantity() * trade.getPrice(),
                trade.getRealizedProfit(),
                trade.getTradedAt()
        );
    }
}
