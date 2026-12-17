package com.portfolio.stockmanager.domain.snapshot.dto;

import com.portfolio.stockmanager.domain.snapshot.entity.PortfolioSnapshot;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class SnapshotResponseTest {

    @Test
    void 손익과_수익률을_계산한다() {
        assertThat(response(1000, 750))
                .isEqualTo(new SnapshotResponse(LocalDate.of(2025, 3, 4), 1000, 750, -250, -25.0));
    }

    @Test
    void 투자금액이_0이면_수익률은_0이다() {
        assertThat(response(0, 0).profitRate()).isZero();
    }

    private static SnapshotResponse response(long investment, long value) {
        return SnapshotResponse.from(PortfolioSnapshot.builder()
                .snapshotDate(LocalDate.of(2025, 3, 4))
                .totalInvestment(investment).totalValue(value).build());
    }
}
