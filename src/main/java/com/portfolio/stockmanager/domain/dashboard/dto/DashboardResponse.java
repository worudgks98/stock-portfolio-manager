package com.portfolio.stockmanager.domain.dashboard.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class DashboardResponse {

    private Long totalInvestment;
    private Long totalCurrentValue;
    private Long profit;
    private Double profitRate;
    /** 매도로 확정된 손익 합계 */
    private Long realizedProfit;
}
