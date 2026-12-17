package com.portfolio.stockmanager.domain.stock.controller;

import com.portfolio.stockmanager.domain.snapshot.service.SnapshotService;
import com.portfolio.stockmanager.domain.stock.dto.BuyResponse;
import com.portfolio.stockmanager.domain.stock.dto.PriceQuote;
import com.portfolio.stockmanager.domain.stock.dto.SellResponse;
import com.portfolio.stockmanager.domain.stock.dto.StockResponse;
import com.portfolio.stockmanager.domain.stock.dto.StockSaveRequest;
import com.portfolio.stockmanager.domain.stock.dto.TickerResponse;
import com.portfolio.stockmanager.domain.stock.service.StockService;
import com.portfolio.stockmanager.global.config.SecurityConfig;
import com.portfolio.stockmanager.global.exception.ApiException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static com.portfolio.stockmanager.support.Fixtures.SAMSUNG;
import static com.portfolio.stockmanager.support.Fixtures.stock;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StockApiController.class)
@Import(SecurityConfig.class)
class StockApiControllerTest {

    private static final String LOGIN = "LOGIN_MEMBER_ID";
    private static final String VALID_BUY = """
            {"stockName":"삼성전자","ticker":"005930.KS","quantity":0.5,"buyPrice":70000,
             "fee":100,"tradedDate":"2025-03-04"}""";

    @Autowired MockMvc mockMvc;
    @MockitoBean StockService stockService;
    @MockitoBean SnapshotService snapshotService;

    @ParameterizedTest
    @CsvSource({
            "GET, /api/stocks", "POST, /api/stocks", "PUT, /api/stocks/1", "DELETE, /api/stocks/1",
            "POST, /api/stocks/1/sell", "POST, /api/stocks/refresh",
            "GET, /api/stocks/search", "GET, /api/stocks/sort/profit-rate"
    })
    void 로그인하지_않으면_보유_종목에_접근할_수_없다(String method, String url) throws Exception {
        String body = url.endsWith("/sell") ? "{\"quantity\":1,\"price\":1}" : VALID_BUY;

        mockMvc.perform(request(HttpMethod.valueOf(method), url)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(stockService, snapshotService);
    }

    @Test
    void 매수_요청을_전달하고_포트폴리오를_기록한다() throws Exception {
        when(stockService.buy(eq(1L), any()))
                .thenReturn(new BuyResponse(10L, true, new BigDecimal("1.5"), 65000));

        mockMvc.perform(post("/api/stocks").sessionAttr(LOGIN, 1L)
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BUY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.merged").value(true))
                .andExpect(jsonPath("$.quantity").value(1.5))
                .andExpect(jsonPath("$.averagePrice").value(65000));

        ArgumentCaptor<StockSaveRequest> request = ArgumentCaptor.forClass(StockSaveRequest.class);
        verify(stockService).buy(eq(1L), request.capture());
        assertThat(request.getValue().getQuantity()).isEqualByComparingTo("0.5");
        assertThat(request.getValue().getFee()).isEqualTo(100);
        assertThat(request.getValue().getTradedDate()).isEqualTo(LocalDate.of(2025, 3, 4));
        verify(snapshotService).recordQuietly(1L);
    }

    @Test
    void 입력값이_잘못되면_400과_안내를_반환한다() throws Exception {
        mockMvc.perform(post("/api/stocks").sessionAttr(LOGIN, 1L).contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BUY.replace("0.5", "0")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("수량은 0보다 커야 합니다."));

        verifyNoInteractions(stockService);
    }

    @Test
    void 매도_결과를_반환하고_포트폴리오를_기록한다() throws Exception {
        when(stockService.sell(eq(1L), eq(10L), any()))
                .thenReturn(new SellResponse(39910, new BigDecimal("6")));

        mockMvc.perform(post("/api/stocks/10/sell").sessionAttr(LOGIN, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":4,\"price\":60000,\"fee\":30,\"tax\":20}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.realizedProfit").value(39910))
                .andExpect(jsonPath("$.remainingQuantity").value(6));

        verify(snapshotService).recordQuietly(1L);
    }

    @Test
    void 보유_종목을_조회한다() throws Exception {
        when(stockService.findAll(1L))
                .thenReturn(List.of(new StockResponse(stock(null, "삼성전자", SAMSUNG, "2", 1000, 1500))));

        mockMvc.perform(get("/api/stocks").sessionAttr(LOGIN, 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].stockName").value("삼성전자"))
                .andExpect(jsonPath("$[0].profit").value(1000));
    }

    @Test
    void 종목을_수정한다() throws Exception {
        when(stockService.update(eq(1L), eq(10L), any())).thenReturn(10L);

        mockMvc.perform(put("/api/stocks/10").sessionAttr(LOGIN, 1L)
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BUY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(10));

        verify(snapshotService).recordQuietly(1L);
    }

    @Test
    void 종목을_삭제한다() throws Exception {
        mockMvc.perform(delete("/api/stocks/10").sessionAttr(LOGIN, 1L)).andExpect(status().isOk());

        verify(stockService).delete(1L, 10L);
        verify(snapshotService).recordQuietly(1L);
    }

    @Test
    void 없는_종목을_삭제하면_404이고_기록하지_않는다() throws Exception {
        doThrow(ApiException.notFound("종목이 없습니다.")).when(stockService).delete(1L, 99L);

        mockMvc.perform(delete("/api/stocks/99").sessionAttr(LOGIN, 1L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("종목이 없습니다."));

        verifyNoInteractions(snapshotService);
    }

    @Test
    void 현재가를_갱신하고_갱신된_종목_수를_반환한다() throws Exception {
        when(stockService.refreshPrices(1L)).thenReturn(3);

        mockMvc.perform(post("/api/stocks/refresh").sessionAttr(LOGIN, 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.updated").value(3));

        verify(snapshotService).recordQuietly(1L);
    }

    @Test
    void 종목을_찾으면_티커를_못_찾으면_404를_반환한다() throws Exception {
        when(stockService.findTicker("starbucks"))
                .thenReturn(Optional.of(new TickerResponse("Starbucks Corporation", "SBUX", "US")));
        when(stockService.findTicker("없는종목")).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/stocks/ticker").param("stockName", "starbucks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticker").value("SBUX"));
        mockMvc.perform(get("/api/stocks/ticker").param("stockName", "없는종목"))
                .andExpect(status().isNotFound());
    }

    @Test
    void 현재가를_조회하지_못하면_502를_반환한다() throws Exception {
        when(stockService.getQuote("AAPL"))
                .thenReturn(Optional.of(new PriceQuote("AAPL", "USD", 140000, 100.0, 1400.0)));
        when(stockService.getQuote("FAIL")).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/stocks/quote/AAPL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.priceUsd").value(100.0));
        mockMvc.perform(get("/api/stocks/price/AAPL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(140000.0));
        mockMvc.perform(get("/api/stocks/quote/FAIL")).andExpect(status().isBadGateway());
    }

    @Test
    void 환율을_조회하지_못하면_502를_반환한다() throws Exception {
        when(stockService.getUsdKrwRate()).thenReturn(1400.5, (Double) null);

        mockMvc.perform(get("/api/stocks/exchange-rate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(1400.5));
        mockMvc.perform(get("/api/stocks/exchange-rate")).andExpect(status().isBadGateway());
    }
}
