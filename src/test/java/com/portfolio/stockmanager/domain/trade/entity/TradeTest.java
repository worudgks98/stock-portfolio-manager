package com.portfolio.stockmanager.domain.trade.entity;

import com.portfolio.stockmanager.domain.member.entity.Member;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static com.portfolio.stockmanager.support.Fixtures.member;
import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class TradeTest {

    @Autowired TestEntityManager em;

    @Test
    void 소수점_6자리_수량이_그대로_저장된다() {
        Member member = em.persist(member("me@example.com"));

        Trade saved = em.persistFlushFind(Trade.builder().member(member).type(TradeType.BUY)
                .quantity(new BigDecimal("0.123456")).price(1000).tradedAt(LocalDateTime.now()).build());

        assertThat(saved.getQuantity()).isEqualByComparingTo("0.123456");
        assertThat(saved.getType()).isEqualTo(TradeType.BUY);
    }
}
