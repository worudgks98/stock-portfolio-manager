package com.portfolio.stockmanager.global.scheduler;

import com.portfolio.stockmanager.domain.snapshot.service.SnapshotService;
import com.portfolio.stockmanager.domain.stock.service.StockService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * 전체 보유 종목의 현재가를 주기적으로 갱신하고, 오늘자 포트폴리오 기록을 남긴다.
 * 주기는 application.properties의 stock.refresh.interval-ms로 바꿀 수 있다 (기본 10분).
 */
@Component
@RequiredArgsConstructor
public class PriceRefreshScheduler {

    private static final Logger log = LoggerFactory.getLogger(PriceRefreshScheduler.class);

    private final StockService stockService;
    private final SnapshotService snapshotService;

    @Scheduled(
            initialDelayString = "${stock.refresh.initial-delay-ms:30000}",
            fixedDelayString = "${stock.refresh.interval-ms:600000}"
    )
    public void refresh() {

        try {
            Set<Long> memberIds = stockService.refreshAllPrices();
            memberIds.forEach(snapshotService::recordQuietly);
            log.info("현재가 자동 갱신 완료 : 회원 {}명", memberIds.size());
        } catch (Exception e) {
            log.warn("현재가 자동 갱신 실패 : {}", e.getMessage());
        }
    }
}
