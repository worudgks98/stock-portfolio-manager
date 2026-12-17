package com.portfolio.stockmanager.domain.snapshot.repository;

import com.portfolio.stockmanager.domain.member.entity.Member;
import com.portfolio.stockmanager.domain.snapshot.entity.PortfolioSnapshot;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.time.LocalDate;

import static com.portfolio.stockmanager.support.Fixtures.member;
import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class PortfolioSnapshotRepositoryTest {

    private static final LocalDate DAY = LocalDate.of(2025, 3, 4);

    @Autowired TestEntityManager em;
    @Autowired PortfolioSnapshotRepository snapshotRepository;

    private Member me;

    @BeforeEach
    void setUp() {
        me = em.persist(member("me@example.com"));
        Member other = em.persist(member("other@example.com"));
        save(me, DAY);
        save(me, DAY.minusDays(2));
        save(me, DAY.minusDays(1));
        save(other, DAY);
    }

    @Test
    void 본인의_기록을_날짜순으로_조회한다() {
        assertThat(snapshotRepository.findByMemberIdOrderBySnapshotDateAsc(me.getId()))
                .extracting(PortfolioSnapshot::getSnapshotDate)
                .containsExactly(DAY.minusDays(2), DAY.minusDays(1), DAY);
    }

    @Test
    void 시작일을_포함해_이후_기록만_조회한다() {
        assertThat(snapshotRepository
                .findByMemberIdAndSnapshotDateGreaterThanEqualOrderBySnapshotDateAsc(me.getId(), DAY.minusDays(1)))
                .extracting(PortfolioSnapshot::getSnapshotDate)
                .containsExactly(DAY.minusDays(1), DAY);
    }

    @Test
    void 특정_날짜의_기록을_찾는다() {
        assertThat(snapshotRepository.findByMemberIdAndSnapshotDate(me.getId(), DAY)).isPresent();
        assertThat(snapshotRepository.findByMemberIdAndSnapshotDate(me.getId(), DAY.plusDays(1))).isEmpty();
    }

    private void save(Member member, LocalDate date) {
        em.persist(PortfolioSnapshot.builder().member(member).snapshotDate(date)
                .totalInvestment(1000L).totalValue(2000L).build());
    }
}
