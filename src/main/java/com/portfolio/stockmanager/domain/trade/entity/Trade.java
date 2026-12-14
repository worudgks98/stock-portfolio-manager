package com.portfolio.stockmanager.domain.trade.entity;

import com.portfolio.stockmanager.domain.member.entity.Member;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * 매수/매도 기록. 보유 종목(Stock)이 삭제되어도 남도록 종목 정보를 복사해 저장한다.
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
@Table(name = "trade", indexes = @Index(name = "idx_trade_member", columnList = "member_id, traded_at"))
public class Trade {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    private String stockName;

    private String ticker;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TradeType type;

    @Column(nullable = false)
    private Integer quantity;

    /** 체결가 (원) */
    @Column(nullable = false)
    private Integer price;

    /** 해외 종목 체결가 (달러) */
    private Double priceUsd;

    /** 해외 종목 적용 환율 */
    private Double exchangeRate;

    /** 매도 시 실현손익 (원) */
    private Long realizedProfit;

    @Column(name = "traded_at", nullable = false)
    private LocalDateTime tradedAt;
}
