package com.portfolio.stockmanager.domain.trade.repository;

import com.portfolio.stockmanager.domain.member.entity.Member;
import com.portfolio.stockmanager.domain.trade.entity.Trade;
import com.portfolio.stockmanager.domain.trade.entity.TradeType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static com.portfolio.stockmanager.support.Fixtures.member;
import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class TradeRepositoryTest {

    private static final LocalDateTime DAY = LocalDateTime.of(2025, 3, 4, 0, 0);

    @Autowired TestEntityManager em;
    @Autowired TradeRepository tradeRepository;

    private Member me;
    private Member other;

    @BeforeEach
    void setUp() {
        me = em.persist(member("me@example.com"));
        other = em.persist(member("other@example.com"));
    }

    @Test
    void 최근_거래부터_조회하고_같은_시각이면_나중에_입력한_것이_먼저다() {
        Long first = save(me, TradeType.BUY, null, DAY);
        Long second = save(me, TradeType.SELL, 10L, DAY);
        Long latest = save(me, TradeType.BUY, null, DAY.plusDays(1));
        Long old = save(me, TradeType.BUY, null, DAY.minusDays(1));
        save(other, TradeType.BUY, null, DAY);

        assertThat(tradeRepository.findByMemberIdOrderByTradedAtDescIdDesc(me.getId()))
                .extracting(Trade::getId).containsExactly(latest, second, first, old);
    }

    @Test
    void 본인의_실현손익만_합산한다() {
        save(me, TradeType.SELL, 1000L, DAY);
        save(me, TradeType.SELL, -300L, DAY);
        save(me, TradeType.BUY, null, DAY);
        save(other, TradeType.SELL, 9999L, DAY);

        assertThat(tradeRepository.sumRealizedProfit(me.getId(), TradeType.SELL)).isEqualTo(700);
    }

    @Test
    void 매도_기록이_없으면_실현손익은_0이다() {
        assertThat(tradeRepository.sumRealizedProfit(me.getId(), TradeType.SELL)).isZero();
    }

    private Long save(Member member, TradeType type, Long profit, LocalDateTime tradedAt) {
        return em.persist(Trade.builder().member(member).stockName("삼성전자").ticker("005930.KS")
                .type(type).quantity(BigDecimal.ONE).price(1000).realizedProfit(profit)
                .tradedAt(tradedAt).build()).getId();
    }
}
