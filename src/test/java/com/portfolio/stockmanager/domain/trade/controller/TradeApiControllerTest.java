package com.portfolio.stockmanager.domain.trade.controller;

import com.portfolio.stockmanager.domain.stock.service.StockService;
import com.portfolio.stockmanager.domain.trade.dto.TradeResponse;
import com.portfolio.stockmanager.domain.trade.entity.TradeType;
import com.portfolio.stockmanager.global.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TradeApiController.class)
@Import(SecurityConfig.class)
class TradeApiControllerTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean StockService stockService;

    @Test
    void 매매_기록을_조회한다() throws Exception {
        when(stockService.findTrades(1L)).thenReturn(List.of(new TradeResponse(
                5L, "삼성전자", "005930.KS", TradeType.SELL, new BigDecimal("0.5"), 1000,
                null, null, 500, 10L, 5L, 85L, LocalDateTime.of(2025, 3, 4, 0, 0))));

        mockMvc.perform(get("/api/trades").sessionAttr("LOGIN_MEMBER_ID", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].type").value("SELL"))
                .andExpect(jsonPath("$[0].quantity").value(0.5))
                .andExpect(jsonPath("$[0].realizedProfit").value(85))
                // 화면이 이 형식으로 '시각 없는 거래일'을 구분한다
                .andExpect(jsonPath("$[0].tradedAt").value("2025-03-04T00:00:00"));
    }

    @Test
    void 로그인하지_않으면_조회할_수_없다() throws Exception {
        mockMvc.perform(get("/api/trades")).andExpect(status().isUnauthorized());
    }
}
