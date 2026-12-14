package com.portfolio.stockmanager.domain.stock.repository;

import com.portfolio.stockmanager.domain.stock.entity.Stock;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StockRepository extends JpaRepository<Stock, Long> {

    List<Stock> findByMemberId(Long memberId);

    Optional<Stock> findByIdAndMemberId(Long id, Long memberId);

    List<Stock> findByMemberIdAndTickerOrderByIdAsc(Long memberId, String ticker);
}
