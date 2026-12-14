package com.portfolio.stockmanager.domain.snapshot.service;

import com.portfolio.stockmanager.domain.snapshot.dto.SnapshotResponse;
import com.portfolio.stockmanager.domain.snapshot.entity.PortfolioSnapshot;
import com.portfolio.stockmanager.domain.stock.entity.Stock;
import com.portfolio.stockmanager.domain.member.repository.MemberRepository;
import com.portfolio.stockmanager.domain.snapshot.repository.PortfolioSnapshotRepository;
import com.portfolio.stockmanager.domain.stock.repository.StockRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/**
 * 수익률 추이 차트용 일별 기록. 하루에 한 건을 두고 갱신될 때마다 덮어쓴다.
 */
@Service
@RequiredArgsConstructor
public class SnapshotService {

    private static final Logger log = LoggerFactory.getLogger(SnapshotService.class);
    private static final ZoneId KST = ZoneId.of("Asia/Seoul");

    private final PortfolioSnapshotRepository snapshotRepository;
    private final StockRepository stockRepository;
    private final MemberRepository memberRepository;

    /**
     * 오늘 기록을 저장/갱신한다. 실패해도 본 작업에 영향을 주지 않도록 예외를 삼킨다.
     * (다른 트랜잭션 밖에서 호출할 것)
     */
    public void recordQuietly(Long memberId) {

        try {
            record(memberId);
        } catch (Exception e) {
            log.warn("포트폴리오 기록 저장 실패 : memberId={} ({})", memberId, e.getMessage());
        }
    }

    @Transactional
    public void record(Long memberId) {

        long investment = 0;
        long value = 0;

        for (Stock stock : stockRepository.findByMemberId(memberId)) {
            investment += stock.getInvestment();
            value += stock.getCurrentValue();
        }

        LocalDate today = LocalDate.now(KST);

        PortfolioSnapshot snapshot = snapshotRepository
                .findByMemberIdAndSnapshotDate(memberId, today)
                .orElseGet(() -> PortfolioSnapshot.builder()
                        .member(memberRepository.getReferenceById(memberId))
                        .snapshotDate(today)
                        .build());

        snapshot.update(investment, value);
        snapshotRepository.save(snapshot);
    }

    /** days가 0 이하면 전체 기간 */
    @Transactional(readOnly = true)
    public List<SnapshotResponse> history(Long memberId, int days) {

        List<PortfolioSnapshot> snapshots = days <= 0
                ? snapshotRepository.findByMemberIdOrderBySnapshotDateAsc(memberId)
                : snapshotRepository.findByMemberIdAndSnapshotDateGreaterThanEqualOrderBySnapshotDateAsc(
                        memberId, LocalDate.now(KST).minusDays(days - 1L));

        return snapshots.stream()
                .map(SnapshotResponse::from)
                .toList();
    }
}
