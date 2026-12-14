package com.portfolio.stockmanager.repository;

import com.portfolio.stockmanager.entity.PortfolioSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PortfolioSnapshotRepository extends JpaRepository<PortfolioSnapshot, Long> {

    Optional<PortfolioSnapshot> findByMemberIdAndSnapshotDate(Long memberId, LocalDate snapshotDate);

    List<PortfolioSnapshot> findByMemberIdOrderBySnapshotDateAsc(Long memberId);

    List<PortfolioSnapshot> findByMemberIdAndSnapshotDateGreaterThanEqualOrderBySnapshotDateAsc(
            Long memberId, LocalDate from);
}
