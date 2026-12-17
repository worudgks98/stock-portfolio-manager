package com.portfolio.stockmanager.domain.stock.dto;

import java.math.BigDecimal;

/**
 * @param merged 이미 보유한 종목에 합쳐졌는지 여부
 */
public record BuyResponse(Long id, boolean merged, BigDecimal quantity, int averagePrice) {
}
