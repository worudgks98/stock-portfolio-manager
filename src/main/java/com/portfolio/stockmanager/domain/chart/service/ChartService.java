package com.portfolio.stockmanager.domain.chart.service;

import com.portfolio.stockmanager.domain.chart.dto.AllocationResponse;
import com.portfolio.stockmanager.domain.stock.repository.StockRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ChartService {

    private final StockRepository stockRepository;

    // 프론트의 비중 차트와 같은 기준(평가금액)으로 계산
    @Transactional(readOnly = true)
    public List<AllocationResponse> getAllocation(Long memberId){

        return stockRepository.findByMemberId(memberId)
                .stream()
                .map(stock -> new AllocationResponse(
                        stock.getStockName(),
                        stock.getCurrentValue()
                ))
                .toList();
    }
}
