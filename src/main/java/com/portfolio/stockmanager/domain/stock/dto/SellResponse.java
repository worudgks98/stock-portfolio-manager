package com.portfolio.stockmanager.domain.stock.dto;

import java.math.BigDecimal;

public record SellResponse(long realizedProfit, BigDecimal remainingQuantity) {
}
