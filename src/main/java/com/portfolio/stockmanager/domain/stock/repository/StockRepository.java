package com.portfolio.stockmanager.domain.stock.repository;

import com.portfolio.stockmanager.domain.stock.entity.Stock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface StockRepository extends JpaRepository<Stock, Long> {

    List<Stock> findByMemberId(Long memberId);

    Optional<Stock> findByIdAndMemberId(Long id, Long memberId);

    List<Stock> findByMemberIdAndTickerOrderByIdAsc(Long memberId, String ticker);

    @Query("select distinct s.ticker from Stock s where s.member.id = :memberId")
    Set<String> findTickersByMemberId(@Param("memberId") Long memberId);

    @Query("select distinct s.ticker from Stock s")
    Set<String> findAllTickers();

    @Query("select distinct s.member.id from Stock s")
    Set<Long> findMemberIds();

    /** 시세 컬럼만 바꾼다. 수량·평균 매수가는 건드리지 않으므로 동시에 일어난 매매를 덮어쓰지 않는다. */
    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Stock s set s.currentPrice = :price, s.currentPriceUsd = :priceUsd, "
            + "s.exchangeRate = :rate, s.priceUpdatedAt = :updatedAt "
            + "where s.ticker = :ticker and (:memberId is null or s.member.id = :memberId)")
    int updatePrice(@Param("ticker") String ticker,
                    @Param("memberId") Long memberId,
                    @Param("price") Integer price,
                    @Param("priceUsd") Double priceUsd,
                    @Param("rate") Double rate,
                    @Param("updatedAt") LocalDateTime updatedAt);
}
