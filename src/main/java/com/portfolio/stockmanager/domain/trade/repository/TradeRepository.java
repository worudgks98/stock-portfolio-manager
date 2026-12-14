package com.portfolio.stockmanager.domain.trade.repository;

import com.portfolio.stockmanager.domain.trade.entity.Trade;
import com.portfolio.stockmanager.domain.trade.entity.TradeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TradeRepository extends JpaRepository<Trade, Long> {

    List<Trade> findByMemberIdOrderByTradedAtDescIdDesc(Long memberId);

    @Query("select coalesce(sum(t.realizedProfit), 0) from Trade t "
            + "where t.member.id = :memberId and t.type = :type")
    long sumRealizedProfit(@Param("memberId") Long memberId, @Param("type") TradeType type);
}
