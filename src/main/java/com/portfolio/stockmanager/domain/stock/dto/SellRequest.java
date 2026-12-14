package com.portfolio.stockmanager.domain.stock.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SellRequest {

    @NotNull(message = "매도 수량을 입력하세요.")
    @Positive(message = "매도 수량은 1 이상이어야 합니다.")
    private Integer quantity;

    /** 매도가 (원). 해외 종목은 달러 매도가 × 매도 환율 */
    @NotNull(message = "매도가를 입력하세요.")
    @Positive(message = "매도가는 0보다 커야 합니다.")
    private Integer price;

    /** 해외 종목의 매도 환율 */
    @Positive(message = "환율이 올바르지 않습니다.")
    private Double exchangeRate;
}
