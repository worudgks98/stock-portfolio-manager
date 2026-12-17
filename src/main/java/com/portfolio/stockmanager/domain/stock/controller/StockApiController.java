package com.portfolio.stockmanager.domain.stock.controller;

import com.portfolio.stockmanager.global.config.LoginSession;
import com.portfolio.stockmanager.domain.stock.dto.BuyResponse;
import com.portfolio.stockmanager.domain.stock.dto.PriceQuote;
import com.portfolio.stockmanager.domain.stock.dto.SellRequest;
import com.portfolio.stockmanager.domain.stock.dto.SellResponse;
import com.portfolio.stockmanager.domain.stock.dto.StockResponse;
import com.portfolio.stockmanager.domain.stock.dto.StockSaveRequest;
import com.portfolio.stockmanager.domain.stock.dto.TickerResponse;
import com.portfolio.stockmanager.global.exception.ApiException;
import com.portfolio.stockmanager.domain.snapshot.service.SnapshotService;
import com.portfolio.stockmanager.domain.stock.service.StockService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/stocks")
public class StockApiController {

    private final StockService stockService;
    private final SnapshotService snapshotService;

    /** 매수 (같은 종목이 있으면 평균단가로 합산) */
    @PostMapping
    public BuyResponse buy(HttpServletRequest httpRequest,
                           @Valid @RequestBody StockSaveRequest request) {
        Long memberId = LoginSession.requireMemberId(httpRequest);
        BuyResponse response = stockService.buy(memberId, request);
        snapshotService.recordQuietly(memberId);
        return response;
    }

    @PostMapping("/{id}/sell")
    public SellResponse sell(HttpServletRequest httpRequest,
                             @PathVariable Long id,
                             @Valid @RequestBody SellRequest request) {
        Long memberId = LoginSession.requireMemberId(httpRequest);
        SellResponse response = stockService.sell(memberId, id, request);
        snapshotService.recordQuietly(memberId);
        return response;
    }

    @GetMapping
    public List<StockResponse> findAll(HttpServletRequest httpRequest) {
        return stockService.findAll(LoginSession.requireMemberId(httpRequest));
    }

    @PutMapping("/{id}")
    public Long update(HttpServletRequest httpRequest,
                       @PathVariable Long id,
                       @Valid @RequestBody StockSaveRequest request) {
        Long memberId = LoginSession.requireMemberId(httpRequest);
        Long updatedId = stockService.update(memberId, id, request);
        snapshotService.recordQuietly(memberId);
        return updatedId;
    }

    @DeleteMapping("/{id}")
    public Map<String, String> delete(HttpServletRequest httpRequest,
                                      @PathVariable Long id) {
        Long memberId = LoginSession.requireMemberId(httpRequest);
        stockService.delete(memberId, id);
        snapshotService.recordQuietly(memberId);
        return Map.of("message", "삭제 완료");
    }

    @GetMapping("/search")
    public List<StockResponse> search(HttpServletRequest httpRequest,
                                      @RequestParam(defaultValue = "") String keyword) {
        return stockService.search(LoginSession.requireMemberId(httpRequest), keyword);
    }

    @GetMapping("/sort/profit-rate")
    public List<StockResponse> sortByProfitRate(HttpServletRequest httpRequest) {
        return stockService.sortByProfitRate(LoginSession.requireMemberId(httpRequest));
    }

    @PostMapping("/refresh")
    public Map<String, Integer> refreshPrices(HttpServletRequest httpRequest) {
        Long memberId = LoginSession.requireMemberId(httpRequest);
        int updated = stockService.refreshPrices(memberId);
        snapshotService.recordQuietly(memberId);
        return Map.of("updated", updated);
    }

    /** 자동완성용 종목 목록 */
    @GetMapping("/tickers")
    public List<TickerResponse> tickers() {
        return stockService.tickers();
    }

    @GetMapping("/ticker")
    public TickerResponse findTicker(@RequestParam String stockName) {
        return stockService.findTicker(stockName)
                .orElseThrow(() -> ApiException.notFound("종목을 찾지 못했습니다. 한국 종목은 6자리 종목코드(예: 005930), 미국 종목은 티커(예: SBUX)로 입력해 보세요."));
    }

    /** 현재가 (원화 + 해외 종목은 달러·환율) */
    @GetMapping("/quote/{ticker}")
    public PriceQuote quote(@PathVariable String ticker) {
        return stockService.getQuote(ticker)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_GATEWAY, "현재가를 조회하지 못했습니다."));
    }

    @GetMapping("/price/{ticker}")
    public Double getPrice(@PathVariable String ticker){
        return quote(ticker).priceKrw();
    }

    @GetMapping("/exchange-rate")
    public Double exchangeRate() {

        Double rate = stockService.getUsdKrwRate();

        if (rate == null) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "환율을 조회하지 못했습니다.");
        }

        return rate;
    }
}
