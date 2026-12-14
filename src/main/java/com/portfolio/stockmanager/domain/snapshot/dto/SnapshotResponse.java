package com.portfolio.stockmanager.domain.snapshot.dto;

import com.portfolio.stockmanager.domain.snapshot.entity.PortfolioSnapshot;

import java.time.LocalDate;

public record SnapshotResponse(
        LocalDate date,
        long totalInvestment,
        long totalValue,
        long profit,
        double profitRate
) {

    public static SnapshotResponse from(PortfolioSnapshot snapshot) {
        long investment = snapshot.getTotalInvestment();
        long value = snapshot.getTotalValue();
        long profit = value - investment;
        double rate = investment == 0 ? 0.0 : (double) profit / investment * 100;
        return new SnapshotResponse(snapshot.getSnapshotDate(), investment, value, profit, rate);
    }
}
