package com.portfolio.stockmanager.domain.stock.dto;

import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
public class SellRequest {

    @NotNull(message = "매도 수량을 입력하세요.")
    @Positive(message = "매도 수량은 0보다 커야 합니다.")
    @Digits(integer = 12, fraction = 6, message = "수량은 소수점 6자리까지 입력할 수 있습니다.")
    private BigDecimal quantity;

    /** 매도가 (원). 해외 종목은 달러 매도가 × 매도 환율 */
    @NotNull(message = "매도가를 입력하세요.")
    @Positive(message = "매도가는 0보다 커야 합니다.")
    private Integer price;

    /** 해외 종목의 매도 환율 */
    @Positive(message = "환율이 올바르지 않습니다.")
    private Double exchangeRate;

    /** 매도 수수료 (원) */
    @PositiveOrZero(message = "수수료는 0 이상이어야 합니다.")
    private Long fee;

    /** 매도 세금 (원) */
    @PositiveOrZero(message = "세금은 0 이상이어야 합니다.")
    private Long tax;

    /** 거래일. 비우거나 오늘이면 현재 시각으로 기록한다 */
    private LocalDate tradedDate;
}
