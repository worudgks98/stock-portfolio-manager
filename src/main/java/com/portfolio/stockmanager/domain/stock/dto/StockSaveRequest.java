package com.portfolio.stockmanager.domain.stock.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class StockSaveRequest {

    @NotBlank(message = "종목명을 입력하세요.")
    private String stockName;

    @NotBlank(message = "등록된 종목명을 입력해 티커를 조회하세요.")
    private String ticker;

    @NotNull(message = "수량을 입력하세요.")
    @Positive(message = "수량은 1 이상이어야 합니다.")
    private Integer quantity;

    /** 매수가 (원). 해외 종목은 달러 매수가 × 매수 환율 */
    @NotNull(message = "매수가를 입력하세요.")
    @Positive(message = "매수가는 0보다 커야 합니다.")
    private Integer buyPrice;

    /** 해외 종목의 매수 환율. 비우면 현재 환율을 사용 */
    @Positive(message = "환율이 올바르지 않습니다.")
    private Double buyExchangeRate;

    /** 서버에서 현재가 조회에 실패했을 때만 쓰는 값 */
    @PositiveOrZero(message = "현재가가 올바르지 않습니다.")
    private Integer currentPrice;
}
