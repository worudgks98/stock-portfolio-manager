package com.portfolio.stockmanager.domain.dashboard.service;

import com.portfolio.stockmanager.domain.dashboard.dto.DashboardResponse;
import com.portfolio.stockmanager.domain.stock.entity.Stock;
import com.portfolio.stockmanager.domain.trade.entity.TradeType;
import com.portfolio.stockmanager.domain.stock.repository.StockRepository;
import com.portfolio.stockmanager.domain.trade.repository.TradeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final StockRepository stockRepository;
    private final TradeRepository tradeRepository;

    @Transactional(readOnly = true)
    public DashboardResponse getDashboard(Long memberId){

        List<Stock> stocks = stockRepository.findByMemberId(memberId);

        long totalInvestment = 0;
        long totalCurrentValue = 0;

        for(Stock stock : stocks){
            totalInvestment += stock.getInvestment();
            totalCurrentValue += stock.getCurrentValue();
        }

        long profit = totalCurrentValue - totalInvestment;

        double profitRate = 0.0;

        if(totalInvestment != 0){
            profitRate = (double) profit/totalInvestment*100;
        }

        long realizedProfit = tradeRepository.sumRealizedProfit(memberId, TradeType.SELL);

        return new DashboardResponse(totalInvestment, totalCurrentValue, profit, profitRate, realizedProfit);
    }
}
