package com.portfolio.stockmanager.domain.stock.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
public class StockSaveRequest {

    @NotBlank(message = "종목명을 입력하세요.")
    private String stockName;

    @NotBlank(message = "등록된 종목명을 입력해 티커를 조회하세요.")
    private String ticker;

    @NotNull(message = "수량을 입력하세요.")
    @Positive(message = "수량은 0보다 커야 합니다.")
    @Digits(integer = 12, fraction = 6, message = "수량은 소수점 6자리까지 입력할 수 있습니다.")
    private BigDecimal quantity;

    /** 매수가 (원). 해외 종목은 달러 매수가 × 매수 환율 */
    @NotNull(message = "매수가를 입력하세요.")
    @Positive(message = "매수가는 0보다 커야 합니다.")
    private Integer buyPrice;

    /** 해외 종목의 매수 환율. 비우면 현재 환율을 사용 */
    @Positive(message = "환율이 올바르지 않습니다.")
    private Double buyExchangeRate;

    /** 매수 수수료 (원). 수정할 때는 보유분의 누적 매수 수수료 */
    @PositiveOrZero(message = "수수료는 0 이상이어야 합니다.")
    private Long fee;

    /** 거래일. 비우거나 오늘이면 현재 시각으로 기록한다 */
    private LocalDate tradedDate;

    /** 서버에서 현재가 조회에 실패했을 때만 쓰는 값 */
    @PositiveOrZero(message = "현재가가 올바르지 않습니다.")
    private Integer currentPrice;
}
