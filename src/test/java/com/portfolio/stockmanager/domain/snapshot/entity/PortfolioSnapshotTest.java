package com.portfolio.stockmanager.domain.snapshot.entity;

import com.portfolio.stockmanager.domain.member.entity.Member;
import jakarta.persistence.PersistenceException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.time.LocalDate;

import static com.portfolio.stockmanager.support.Fixtures.member;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
class PortfolioSnapshotTest {

    @Autowired TestEntityManager em;

    @Test
    void 총액을_갱신한다() {
        PortfolioSnapshot snapshot = snapshot(null);

        snapshot.update(3000, 4000);

        assertThat(snapshot.getTotalInvestment()).isEqualTo(3000);
        assertThat(snapshot.getTotalValue()).isEqualTo(4000);
    }

    @Test
    void 같은_회원은_하루에_한_건만_저장할_수_있다() {
        Member member = em.persist(member("me@example.com"));
        em.persistAndFlush(snapshot(member));

        assertThatThrownBy(() -> em.persistAndFlush(snapshot(member)))
                .isInstanceOf(PersistenceException.class);
    }

    private static PortfolioSnapshot snapshot(Member member) {
        return PortfolioSnapshot.builder().member(member).snapshotDate(LocalDate.of(2025, 3, 4))
                .totalInvestment(1000L).totalValue(2000L).build();
    }
}
