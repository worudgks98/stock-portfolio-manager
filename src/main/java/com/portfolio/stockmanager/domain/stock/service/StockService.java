package com.portfolio.stockmanager.domain.stock.service;

import com.portfolio.stockmanager.domain.stock.dto.BuyResponse;
import com.portfolio.stockmanager.domain.stock.dto.PriceQuote;
import com.portfolio.stockmanager.domain.stock.dto.SellRequest;
import com.portfolio.stockmanager.domain.stock.dto.SellResponse;
import com.portfolio.stockmanager.domain.stock.dto.StockResponse;
import com.portfolio.stockmanager.domain.stock.dto.StockSaveRequest;
import com.portfolio.stockmanager.domain.stock.dto.TickerResponse;
import com.portfolio.stockmanager.domain.trade.dto.TradeResponse;
import com.portfolio.stockmanager.domain.member.entity.Member;
import com.portfolio.stockmanager.domain.stock.entity.Stock;
import com.portfolio.stockmanager.domain.trade.entity.Trade;
import com.portfolio.stockmanager.domain.trade.entity.TradeType;
import com.portfolio.stockmanager.global.exception.ApiException;
import com.portfolio.stockmanager.domain.member.repository.MemberRepository;
import com.portfolio.stockmanager.domain.stock.repository.StockRepository;
import com.portfolio.stockmanager.domain.trade.repository.TradeRepository;
import com.portfolio.stockmanager.global.util.Tickers;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StockService {

    private final StockRepository stockRepository;
    private final MemberRepository memberRepository;
    private final TradeRepository tradeRepository;
    private final PriceService priceService;
    private final TickerCatalog tickerCatalog;

    /**
     * 매수. 이미 같은 티커를 보유하고 있으면 수량을 합치고 평균 매수가를 다시 계산한다.
     */
    @Transactional
    public BuyResponse buy(Long memberId, StockSaveRequest request){

        Member member = memberRepository.findById(memberId)
                .orElseThrow(ApiException::unauthorized);

        String ticker = request.getTicker().trim();
        Optional<PriceQuote> quote = priceService.getQuote(ticker);
        Double buyRate = resolveBuyRate(ticker, request.getBuyExchangeRate(), quote);

        List<Stock> holdings =
                stockRepository.findByMemberIdAndTickerOrderByIdAsc(memberId, ticker);

        boolean merged = !holdings.isEmpty();
        Stock stock;

        if (merged) {
            stock = holdings.get(0);
        } else {
            stock = Stock.builder()
                    .stockName(request.getStockName().trim())
                    .ticker(ticker)
                    .quantity(0)
                    .buyPrice(0)
                    .member(member)
                    .build();
        }

        stock.addBuy(request.getQuantity(), request.getBuyPrice(), buyRate);
        applyQuoteOrFallback(stock, quote, request);
        stockRepository.save(stock);

        tradeRepository.save(Trade.builder()
                .member(member)
                .stockName(stock.getStockName())
                .ticker(ticker)
                .type(TradeType.BUY)
                .quantity(request.getQuantity())
                .price(request.getBuyPrice())
                .priceUsd(buyRate == null ? null : request.getBuyPrice() / buyRate)
                .exchangeRate(buyRate)
                .tradedAt(LocalDateTime.now())
                .build());

        return new BuyResponse(stock.getId(), merged, stock.getQuantity(), stock.getBuyPrice());
    }

    /**
     * 매도. 실현손익 = (매도가 − 평균 매수가) × 수량. 전량 매도하면 보유 목록에서 제거한다.
     */
    @Transactional
    public SellResponse sell(Long memberId, Long id, SellRequest request) {

        Stock stock = findOwnedStock(memberId, id);
        int sellQuantity = request.getQuantity();
        int holding = stock.getQuantity() == null ? 0 : stock.getQuantity();

        if (sellQuantity > holding) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "보유 수량(" + holding + "주)보다 많이 팔 수 없습니다.");
        }

        int buyPrice = stock.getBuyPrice() == null ? 0 : stock.getBuyPrice();
        long realizedProfit = (long) (request.getPrice() - buyPrice) * sellQuantity;

        Double rate = stock.isForeign()
                ? Optional.ofNullable(request.getExchangeRate()).orElse(stock.getExchangeRate())
                : null;

        tradeRepository.save(Trade.builder()
                .member(stock.getMember())
                .stockName(stock.getStockName())
                .ticker(stock.getTicker())
                .type(TradeType.SELL)
                .quantity(sellQuantity)
                .price(request.getPrice())
                .priceUsd(rate == null ? null : request.getPrice() / rate)
                .exchangeRate(rate)
                .realizedProfit(realizedProfit)
                .tradedAt(LocalDateTime.now())
                .build());

        int remaining = holding - sellQuantity;

        if (remaining == 0) {
            stockRepository.delete(stock);
        } else {
            stock.reduceQuantity(sellQuantity);
        }

        return new SellResponse(realizedProfit, remaining);
    }

    @Transactional(readOnly = true)
    public List<StockResponse> findAll(Long memberId){

        return stockRepository.findByMemberId(memberId)
                .stream()
                .map(StockResponse::new)
                .toList();
    }

    /** 보유 정보 직접 수정 (입력 실수 정정용, 매매 기록은 남기지 않음) */
    @Transactional
    public Long update(Long memberId, Long id, StockSaveRequest request){

        Stock stock = findOwnedStock(memberId, id);

        String ticker = request.getTicker().trim();
        Optional<PriceQuote> quote = priceService.getQuote(ticker);

        stock.update(request.getStockName().trim(),
                ticker,
                request.getQuantity(),
                request.getBuyPrice(),
                resolveBuyRate(ticker, request.getBuyExchangeRate(), quote)
        );

        applyQuoteOrFallback(stock, quote, request);

        return stock.getId();
    }

    @Transactional
    public void delete(Long memberId, Long id){

        stockRepository.delete(findOwnedStock(memberId, id));
    }

    @Transactional(readOnly = true)
    public List<TradeResponse> findTrades(Long memberId) {

        return tradeRepository.findByMemberIdOrderByTradedAtDescIdDesc(memberId)
                .stream()
                .map(TradeResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<StockResponse> search(Long memberId, String keyword) {

        String normalized = keyword == null
                ? ""
                : keyword.trim().toLowerCase(Locale.ROOT);

        return stockRepository
                .findByMemberId(memberId)
                .stream()
                .filter(stock -> stock.getStockName() != null
                        && stock.getStockName()
                                .toLowerCase(Locale.ROOT)
                                .contains(normalized))
                .map(StockResponse::new)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<StockResponse> sortByProfitRate(Long memberId) {

        return stockRepository.findByMemberId(memberId)
                .stream()
                .map(StockResponse::new)
                .sorted(Comparator.comparing(StockResponse::getProfitRate).reversed())
                .toList();
    }

    /** 로그인한 회원의 종목 현재가 갱신. 갱신된 종목 수를 반환. */
    @Transactional
    public int refreshPrices(Long memberId) {

        return applyQuotes(stockRepository.findByMemberId(memberId));
    }

    /** 스케줄러용: 전체 종목 현재가 갱신. 보유 종목이 있는 회원 id 목록을 반환. */
    @Transactional
    public Set<Long> refreshAllPrices() {

        List<Stock> stocks = stockRepository.findAll();
        applyQuotes(stocks);

        return stocks.stream()
                .map(stock -> stock.getMember().getId())
                .collect(Collectors.toSet());
    }

    public Optional<PriceQuote> getQuote(String ticker) {
        return priceService.getQuote(ticker);
    }

    public Double getUsdKrwRate() {
        return priceService.getUsdKrwRate();
    }

    public Optional<String> findTicker(String stockName) {
        return tickerCatalog.findTicker(stockName);
    }

    public List<TickerResponse> tickers() {
        return tickerCatalog.list();
    }

    // 같은 티커는 한 번만 조회
    private int applyQuotes(List<Stock> stocks) {

        Set<String> tickers = stocks.stream()
                .map(Stock::getTicker)
                .filter(Tickers::isValid)
                .collect(Collectors.toSet());

        Map<String, PriceQuote> quotes = priceService.getQuotes(tickers);

        int updated = 0;

        for (Stock stock : stocks) {
            PriceQuote quote = quotes.get(stock.getTicker());
            if (quote != null) {
                stock.applyQuote(quote);
                updated++;
            }
        }

        return updated;
    }

    // 다른 회원의 종목이면 존재하지 않는 것처럼 처리
    private Stock findOwnedStock(Long memberId, Long id) {

        return stockRepository.findByIdAndMemberId(id, memberId)
                .orElseThrow(() -> ApiException.notFound("종목이 없습니다."));
    }

    // 해외 종목은 매수 환율이 필요. 입력이 없으면 현재 환율을 사용한다.
    private Double resolveBuyRate(String ticker, Double requested, Optional<PriceQuote> quote) {

        if (Tickers.isKorean(ticker)) {
            return null;
        }

        if (requested != null) {
            return requested;
        }

        return quote.map(PriceQuote::exchangeRate)
                .or(() -> Optional.ofNullable(priceService.getUsdKrwRate()))
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_GATEWAY,
                        "환율을 조회하지 못했습니다. 매수 환율을 직접 입력해 주세요."));
    }

    // 시세 조회에 실패하면 클라이언트가 보낸 현재가 → 매수가 순으로 사용
    private void applyQuoteOrFallback(Stock stock, Optional<PriceQuote> quote, StockSaveRequest request) {

        if (quote.isPresent()) {
            stock.applyQuote(quote.get());
            return;
        }

        if (request.getCurrentPrice() != null) {
            stock.updateCurrentPrice(request.getCurrentPrice());
        } else if (stock.getCurrentPrice() == null) {
            stock.updateCurrentPrice(stock.getBuyPrice());
        }
    }
}
