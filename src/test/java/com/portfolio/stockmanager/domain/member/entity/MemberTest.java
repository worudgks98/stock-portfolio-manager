package com.portfolio.stockmanager.domain.member.entity;

import jakarta.persistence.PersistenceException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import static com.portfolio.stockmanager.support.Fixtures.member;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
class MemberTest {

    @Autowired TestEntityManager em;

    @Test
    void 빌더로_만들어도_보유_종목은_빈_목록이다() {
        assertThat(member("a@example.com").getStocks()).isEmpty();
    }

    @Test
    void 같은_이메일은_두_번_저장할_수_없다() {
        em.persistAndFlush(member("a@example.com"));

        assertThatThrownBy(() -> em.persistAndFlush(member("a@example.com")))
                .isInstanceOf(PersistenceException.class);
    }
}
