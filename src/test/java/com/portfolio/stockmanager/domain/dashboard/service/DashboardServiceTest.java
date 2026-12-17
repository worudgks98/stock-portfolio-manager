package com.portfolio.stockmanager.domain.dashboard.service;

import com.portfolio.stockmanager.domain.dashboard.dto.DashboardResponse;
import com.portfolio.stockmanager.domain.stock.repository.StockRepository;
import com.portfolio.stockmanager.domain.trade.entity.TradeType;
import com.portfolio.stockmanager.domain.trade.repository.TradeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static com.portfolio.stockmanager.support.Fixtures.SAMSUNG;
import static com.portfolio.stockmanager.support.Fixtures.stock;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock StockRepository stockRepository;
    @Mock TradeRepository tradeRepository;
    @InjectMocks DashboardService dashboardService;

    @Test
    void 보유_종목과_실현손익을_합산한다() {
        when(stockRepository.findByMemberId(1L)).thenReturn(List.of(
                stock(null, "삼성전자", SAMSUNG, "2", 1000, 1500),
                stock(null, "SK하이닉스", "000660.KS", "1", 2000, 2000)));
        when(tradeRepository.sumRealizedProfit(1L, TradeType.SELL)).thenReturn(700L);

        DashboardResponse response = dashboardService.getDashboard(1L);

        assertThat(response.getTotalInvestment()).isEqualTo(4000);
        assertThat(response.getTotalCurrentValue()).isEqualTo(5000);
        assertThat(response.getProfit()).isEqualTo(1000);
        assertThat(response.getProfitRate()).isEqualTo(25.0);
        assertThat(response.getRealizedProfit()).isEqualTo(700);
    }

    @Test
    void 보유_종목이_없으면_모두_0이다() {
        when(stockRepository.findByMemberId(1L)).thenReturn(List.of());

        DashboardResponse response = dashboardService.getDashboard(1L);

        assertThat(response.getTotalInvestment()).isZero();
        assertThat(response.getProfitRate()).isZero();
    }
}
