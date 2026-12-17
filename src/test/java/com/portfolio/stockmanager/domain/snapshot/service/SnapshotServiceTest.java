package com.portfolio.stockmanager.domain.snapshot.service;

import com.portfolio.stockmanager.domain.member.entity.Member;
import com.portfolio.stockmanager.domain.snapshot.dto.SnapshotResponse;
import com.portfolio.stockmanager.domain.snapshot.entity.PortfolioSnapshot;
import com.portfolio.stockmanager.domain.stock.entity.Stock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;

import java.time.LocalDate;
import java.time.ZoneId;

import static com.portfolio.stockmanager.support.Fixtures.SAMSUNG;
import static com.portfolio.stockmanager.support.Fixtures.member;
import static com.portfolio.stockmanager.support.Fixtures.stock;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

@DataJpaTest
@Import(SnapshotService.class)
class SnapshotServiceTest {

    @Autowired TestEntityManager em;
    @Autowired SnapshotService snapshotService;

    private final LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));
    private Member me;

    @BeforeEach
    void setUp() {
        me = em.persist(member("me@example.com"));
    }

    @Test
    void 보유_종목의_합계를_오늘_날짜로_기록한다() {
        em.persist(stock(me, "삼성전자", SAMSUNG, "2", 1000, 1500));
        em.persist(stock(me, "SK하이닉스", "000660.KS", "0.5", 2000, 1000));

        snapshotService.record(me.getId());

        assertThat(snapshotService.history(me.getId(), 0)).singleElement().satisfies(s -> {
            assertThat(s.date()).isEqualTo(today);
            assertThat(s.totalInvestment()).isEqualTo(3000);
            assertThat(s.totalValue()).isEqualTo(3500);
        });
    }

    @Test
    void 같은_날_다시_기록하면_덮어쓴다() {
        Stock stock = em.persist(stock(me, "삼성전자", SAMSUNG, "1", 1000, 1000));
        snapshotService.record(me.getId());

        stock.updateCurrentPrice(3000);
        snapshotService.record(me.getId());

        assertThat(snapshotService.history(me.getId(), 0))
                .extracting(SnapshotResponse::totalValue).containsExactly(3000L);
    }

    @Test
    void 조회_기간은_오늘을_포함해_계산하고_0이면_전체를_조회한다() {
        for (int daysAgo : new int[]{0, 6, 7}) {
            em.persist(PortfolioSnapshot.builder().member(me).snapshotDate(today.minusDays(daysAgo))
                    .totalInvestment(1L).totalValue(1L).build());
        }

        assertThat(snapshotService.history(me.getId(), 7))
                .extracting(SnapshotResponse::date).containsExactly(today.minusDays(6), today);
        assertThat(snapshotService.history(me.getId(), 0)).hasSize(3);
    }

    @Test
    void 기록에_실패해도_예외를_던지지_않는다() {
        assertThatCode(() -> snapshotService.recordQuietly(null)).doesNotThrowAnyException();
    }
}
