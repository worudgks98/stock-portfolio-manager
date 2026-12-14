package com.portfolio.stockmanager.controller;

import com.portfolio.stockmanager.config.LoginSession;
import com.portfolio.stockmanager.dto.TradeResponse;
import com.portfolio.stockmanager.service.StockService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class TradeApiController {

    private final StockService stockService;

    @GetMapping("/api/trades")
    public List<TradeResponse> trades(HttpServletRequest httpRequest) {
        return stockService.findTrades(LoginSession.requireMemberId(httpRequest));
    }
}
