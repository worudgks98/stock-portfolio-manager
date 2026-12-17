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

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StockService {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");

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

        LocalDateTime tradedAt = resolveTradedAt(request.getTradedDate());
        String ticker = request.getTicker().trim();

        // 외부 조회를 먼저 끝내고 잠근다 (느린 응답 동안 잠금을 잡고 있지 않도록)
        Optional<PriceQuote> quote = priceService.getQuote(ticker);
        Double buyRate = resolveBuyRate(ticker, request.getBuyExchangeRate(), quote);
        long fee = nullToZero(request.getFee());

        Member member = lockMember(memberId);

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
                    .quantity(BigDecimal.ZERO)
                    .buyPrice(0)
                    .member(member)
                    .build();
        }

        stock.addBuy(request.getQuantity(), request.getBuyPrice(), buyRate, fee);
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
                .fee(fee)
                .tradedAt(tradedAt)
                .build());

        return new BuyResponse(stock.getId(), merged, stock.getQuantity(), stock.getBuyPrice());
    }

    /**
     * 매도. 실현손익 = (매도가 − 평균 매수가) × 수량 − 매도 수수료 − 세금 − 매도분의 매수 수수료.
     * 전량 매도하면 보유 목록에서 제거한다.
     */
    @Transactional
    public SellResponse sell(Long memberId, Long id, SellRequest request) {

        LocalDateTime tradedAt = resolveTradedAt(request.getTradedDate());

        lockMember(memberId);
        Stock stock = findOwnedStock(memberId, id);
        BigDecimal sellQuantity = request.getQuantity();
        BigDecimal holding = stock.getQuantity() == null ? BigDecimal.ZERO : stock.getQuantity();

        if (sellQuantity.compareTo(holding) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "보유 수량(" + holding.stripTrailingZeros().toPlainString() + "주)보다 많이 팔 수 없습니다.");
        }

        int buyPrice = stock.getBuyPrice() == null ? 0 : stock.getBuyPrice();
        long fee = nullToZero(request.getFee());
        long tax = nullToZero(request.getTax());
        long buyFee = stock.reduceQuantity(sellQuantity);
        long realizedProfit = sellQuantity
                .multiply(BigDecimal.valueOf((long) request.getPrice() - buyPrice))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact() - fee - tax - buyFee;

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
                .fee(fee)
                .tax(tax)
                .realizedProfit(realizedProfit)
                .tradedAt(tradedAt)
                .build());

        BigDecimal remaining = stock.getQuantity();

        if (remaining.signum() == 0) {
            stockRepository.delete(stock);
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

        String ticker = request.getTicker().trim();
        Optional<PriceQuote> quote = priceService.getQuote(ticker);
        Double buyRate = resolveBuyRate(ticker, request.getBuyExchangeRate(), quote);

        lockMember(memberId);
        Stock stock = findOwnedStock(memberId, id);

        stock.update(request.getStockName().trim(),
                ticker,
                request.getQuantity(),
                request.getBuyPrice(),
                buyRate
        );

        if (request.getFee() != null) {
            stock.setBuyFee(request.getFee());
        }

        applyQuoteOrFallback(stock, quote, request);

        return stock.getId();
    }

    @Transactional
    public void delete(Long memberId, Long id){

        lockMember(memberId);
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
    public int refreshPrices(Long memberId) {

        return updatePrices(stockRepository.findTickersByMemberId(memberId), memberId);
    }

    /** 스케줄러용: 전체 종목 현재가 갱신. 보유 종목이 있는 회원 id 목록을 반환. */
    public Set<Long> refreshAllPrices() {

        updatePrices(stockRepository.findAllTickers(), null);

        return stockRepository.findMemberIds();
    }

    public Optional<PriceQuote> getQuote(String ticker) {
        return priceService.getQuote(ticker);
    }

    public Double getUsdKrwRate() {
        return priceService.getUsdKrwRate();
    }

    /** 등록된 목록에서 먼저 찾고, 없으면 Yahoo에서 찾는다. */
    public Optional<TickerResponse> findTicker(String query) {
        return tickerCatalog.findTicker(query)
                .or(() -> priceService.findTicker(query));
    }

    public List<TickerResponse> tickers() {
        return tickerCatalog.list();
    }

    // 시세 조회(외부 호출)는 트랜잭션 밖에서 하고, 저장은 시세 컬럼만 짧게 한다. memberId가 null이면 전체 회원
    private int updatePrices(Set<String> tickers, Long memberId) {

        Set<String> validTickers = tickers.stream()
                .filter(Tickers::isValid)
                .collect(Collectors.toSet());

        int updated = 0;

        for (PriceQuote quote : priceService.getQuotes(validTickers).values()) {
            updated += stockRepository.updatePrice(
                    quote.ticker(),
                    memberId,
                    (int) Math.round(quote.priceKrw()),
                    quote.priceUsd(),
                    quote.exchangeRate(),
                    LocalDateTime.now());
        }

        return updated;
    }

    private Member lockMember(Long memberId) {
        return memberRepository.findByIdForUpdate(memberId)
                .orElseThrow(ApiException::unauthorized);
    }

    // 지난 날짜는 시각을 알 수 없으므로 0시로 저장한다
    private static LocalDateTime resolveTradedAt(LocalDate date) {

        LocalDateTime now = LocalDateTime.now(KST);

        if (date == null || date.equals(now.toLocalDate())) {
            return now;
        }
        if (date.isAfter(now.toLocalDate())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "거래일은 오늘 이후로 입력할 수 없습니다.");
        }
        return date.atStartOfDay();
    }

    private static long nullToZero(Long value) {
        return value == null ? 0 : value;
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
