package com.portfolio.stockmanager.domain.chart.service;

import com.portfolio.stockmanager.domain.stock.repository.StockRepository;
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
class ChartServiceTest {

    @Mock StockRepository stockRepository;
    @InjectMocks ChartService chartService;

    @Test
    void 비중은_매수금액이_아닌_평가금액으로_계산한다() {
        when(stockRepository.findByMemberId(1L))
                .thenReturn(List.of(stock(null, "삼성전자", SAMSUNG, "2", 1000, 1500)));

        assertThat(chartService.getAllocation(1L)).singleElement().satisfies(a -> {
            assertThat(a.getStockName()).isEqualTo("삼성전자");
            assertThat(a.getInvestment()).isEqualTo(3000);
        });
    }
}
