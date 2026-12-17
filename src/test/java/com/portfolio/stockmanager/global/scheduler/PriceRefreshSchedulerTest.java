package com.portfolio.stockmanager.global.scheduler;

import com.portfolio.stockmanager.domain.snapshot.service.SnapshotService;
import com.portfolio.stockmanager.domain.stock.service.StockService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PriceRefreshSchedulerTest {

    @Mock StockService stockService;
    @Mock SnapshotService snapshotService;
    @InjectMocks PriceRefreshScheduler scheduler;

    @Test
    void 시세를_갱신한_뒤_보유_회원마다_기록을_남긴다() {
        when(stockService.refreshAllPrices()).thenReturn(Set.of(1L, 2L));

        scheduler.refresh();

        verify(snapshotService).recordQuietly(1L);
        verify(snapshotService).recordQuietly(2L);
    }

    @Test
    void 갱신에_실패해도_다음_실행을_위해_예외를_던지지_않는다() {
        when(stockService.refreshAllPrices()).thenThrow(new IllegalStateException("DB 오류"));

        assertThatCode(scheduler::refresh).doesNotThrowAnyException();
        verifyNoInteractions(snapshotService);
    }
}
