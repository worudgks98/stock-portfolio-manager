package com.portfolio.stockmanager.domain.stock.repository;

import com.portfolio.stockmanager.domain.member.entity.Member;
import com.portfolio.stockmanager.domain.stock.entity.Stock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.time.LocalDateTime;

import static com.portfolio.stockmanager.support.Fixtures.APPLE;
import static com.portfolio.stockmanager.support.Fixtures.SAMSUNG;
import static com.portfolio.stockmanager.support.Fixtures.member;
import static com.portfolio.stockmanager.support.Fixtures.stock;
import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class StockRepositoryTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 1, 2, 3, 4);

    @Autowired TestEntityManager em;
    @Autowired StockRepository stockRepository;

    private Member me;
    private Member other;
    private Stock mySamsung;
    private Stock myApple;
    private Stock otherSamsung;

    @BeforeEach
    void setUp() {
        me = em.persist(member("me@example.com"));
        other = em.persist(member("other@example.com"));
        mySamsung = em.persist(stock(me, "삼성전자", SAMSUNG, "1.5", 1000, 1000));
        myApple = em.persist(stock(me, "Apple", APPLE, "2", 100_000, 100_000));
        otherSamsung = em.persist(stock(other, "삼성전자", SAMSUNG, "3", 2000, 2000));
        em.flush();
        em.clear();
    }

    @Test
    void 회원별로_종목을_조회한다() {
        assertThat(stockRepository.findByMemberId(me.getId()))
                .extracting(Stock::getId).containsExactlyInAnyOrder(mySamsung.getId(), myApple.getId());
        assertThat(stockRepository.findByMemberIdAndTickerOrderByIdAsc(me.getId(), SAMSUNG))
                .extracting(Stock::getId).containsExactly(mySamsung.getId());
    }

    @Test
    void 다른_회원의_종목은_id를_알아도_조회되지_않는다() {
        assertThat(stockRepository.findByIdAndMemberId(otherSamsung.getId(), me.getId())).isEmpty();
        assertThat(stockRepository.findByIdAndMemberId(otherSamsung.getId(), other.getId())).isPresent();
    }

    @Test
    void 티커와_보유_회원을_중복_없이_조회한다() {
        assertThat(stockRepository.findAllTickers()).containsExactlyInAnyOrder(SAMSUNG, APPLE);
        assertThat(stockRepository.findTickersByMemberId(other.getId())).containsExactly(SAMSUNG);
        assertThat(stockRepository.findMemberIds()).containsExactlyInAnyOrder(me.getId(), other.getId());
    }

    @Test
    void 회원을_지정하면_그_회원의_시세만_바꾼다() {
        int updated = stockRepository.updatePrice(SAMSUNG, me.getId(), 5000, null, null, NOW);

        assertThat(updated).isEqualTo(1);
        Stock mine = stockRepository.findById(mySamsung.getId()).orElseThrow();
        assertThat(mine.getCurrentPrice()).isEqualTo(5000);
        assertThat(mine.getPriceUpdatedAt()).isEqualTo(NOW);
        assertThat(mine.getQuantity()).isEqualByComparingTo("1.5");
        assertThat(mine.getBuyPrice()).isEqualTo(1000);
        assertThat(stockRepository.findById(otherSamsung.getId()).orElseThrow().getCurrentPrice()).isEqualTo(2000);
    }

    @Test
    void 회원이_null이면_모든_회원의_시세를_바꾼다() {
        assertThat(stockRepository.updatePrice(SAMSUNG, null, 5000, null, null, NOW)).isEqualTo(2);

        assertThat(stockRepository.findById(myApple.getId()).orElseThrow().getCurrentPrice()).isEqualTo(100_000);
    }
}
