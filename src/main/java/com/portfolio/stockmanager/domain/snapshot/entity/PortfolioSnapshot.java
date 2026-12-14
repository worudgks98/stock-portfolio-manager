package com.portfolio.stockmanager.domain.snapshot.entity;

import com.portfolio.stockmanager.domain.member.entity.Member;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

/**
 * 회원별 하루 한 건의 포트폴리오 총액 기록 (수익률 추이 차트용).
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
@Table(
        name = "portfolio_snapshot",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_snapshot_member_date",
                columnNames = {"member_id", "snapshot_date"}
        )
)
public class PortfolioSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @Column(name = "snapshot_date", nullable = false)
    private LocalDate snapshotDate;

    @Column(nullable = false)
    private Long totalInvestment;

    @Column(nullable = false)
    private Long totalValue;

    public void update(long totalInvestment, long totalValue) {
        this.totalInvestment = totalInvestment;
        this.totalValue = totalValue;
    }
}
