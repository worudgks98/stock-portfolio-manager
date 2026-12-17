import { useRef, useState } from "react";
import api, { getErrorMessage } from "../../api.js";
import { dollar, fxRate, isValidFee, isValidShares, shares, today, won } from "../../format.js";
import Icon from "../common/Icon.jsx";
import styles from "./StockForm.module.css";

const isKoreanTicker = (ticker) => /\.(KS|KQ)$/.test(ticker ?? "");

const normalize = (value) =>
  value.toLowerCase().replace(/[\s'’.&-]/g, "");

// 수정 모드면 보유 종목 값으로 초기화 (부모가 key로 다시 마운트시킨다)
function initialState(stock) {
  if (!stock) {
    return {
      stockName: "",
      ticker: "",
      quote: null,
      quantity: "",
      buyPrice: "",
      buyPriceUsd: "",
      buyRate: "",
      tradedDate: today(),
      fee: "",
    };
  }

  const foreign = !isKoreanTicker(stock.ticker);
  const rate = stock.buyExchangeRate ?? stock.exchangeRate ?? null;

  return {
    stockName: stock.stockName,
    ticker: stock.ticker,
    quote: {
      currency: stock.currency,
      priceKrw: stock.currentPrice,
      priceUsd: stock.currentPriceUsd,
      exchangeRate: stock.exchangeRate,
    },
    quantity: String(stock.quantity),
    buyPrice: foreign ? "" : String(stock.buyPrice),
    buyPriceUsd:
      foreign && rate
        ? String(
            (stock.buyPriceUsd ?? stock.buyPrice / rate).toFixed(2)
          )
        : "",
    buyRate: foreign && rate ? rate.toFixed(2) : "",
    tradedDate: "",
    fee: stock.buyFee ? String(stock.buyFee) : "",
  };
}

function StockForm({ tickers, heldTickers, editingStock, onSaved, onCancel }) {
  const [initial] = useState(() => initialState(editingStock));
  const [form, setForm] = useState(initial);
  const [lookingUp, setLookingUp] = useState(false);
  const [saving, setSaving] = useState(false);
  const latestLookup = useRef("");

  const { stockName, ticker, quote, quantity, buyPrice, buyPriceUsd, buyRate, tradedDate, fee } = form;
  const foreign = ticker && !isKoreanTicker(ticker);
  const update = (patch) => setForm((prev) => ({ ...prev, ...patch }));

  const findLocalTicker = (name) => {
    const key = normalize(name);
    const found = tickers.find(
      (t) => normalize(t.name) === key || t.ticker.toLowerCase() === name.toLowerCase()
    );
    return found ?? null;
  };

  // 종목명 → 티커 → 현재가
  const lookup = async (rawName) => {
    const name = rawName.trim();
    if (!name) return;
    latestLookup.current = name;
    setLookingUp(true);

    try {
      const local = findLocalTicker(name);
      let found = local;
      if (!found) {
        const response = await api.get("/api/stocks/ticker", { params: { stockName: name } });
        found = response.data;
      }
      if (latestLookup.current !== name) return;

      update({
        ticker: found.ticker,
        stockName: found.name,
        quote: null,
      });

      const quoteResponse = await api.get(
        `/api/stocks/quote/${encodeURIComponent(found.ticker)}`
      );
      if (latestLookup.current !== name) return;

      const q = quoteResponse.data;
      setForm((prev) => ({
        ...prev,
        quote: q,
        // 해외 종목은 매수 환율 기본값을 현재 환율로
        buyRate: q.exchangeRate && !prev.buyRate ? q.exchangeRate.toFixed(2) : prev.buyRate,
      }));
    } catch (error) {
      if (latestLookup.current !== name) return;
      if (error.response?.status === 404) {
        update({ ticker: "", quote: null });
        alert(getErrorMessage(error, "종목을 찾지 못했습니다."));
      } else {
        alert(getErrorMessage(error, "현재가를 조회하지 못했습니다."));
      }
    } finally {
      if (latestLookup.current === name) setLookingUp(false);
    }
  };

  const handleNameChange = (value) => {
    // 이름이 바뀌면 이전 종목의 티커/현재가로 저장되지 않도록 초기화
    update({ stockName: value, ticker: "", quote: null, buyRate: "" });
    // 자동완성 목록에서 고른 경우 바로 조회
    if (tickers.some((t) => t.name === value)) {
      lookup(value);
    }
  };

  // 화면에는 소수 둘째 자리까지만 보이므로, 고치지 않은 값은 반올림 전 원래 값을 쓴다.
  const original = editingStock?.ticker === ticker ? editingStock : null;
  const originalRate = original?.buyExchangeRate ?? original?.exchangeRate;
  const exactRate =
    originalRate && buyRate === initial.buyRate ? originalRate : Number(buyRate);
  const exactPriceUsd =
    originalRate && buyPriceUsd === initial.buyPriceUsd
      ? original.buyPrice / originalRate
      : Number(buyPriceUsd);

  const buyPriceKrw = foreign ? exactPriceUsd * exactRate : Number(buyPrice);

  const submit = async () => {
    if (!ticker) {
      alert("종목명이나 종목코드를 입력해 종목을 먼저 조회하세요.");
      return;
    }
    if (!isValidShares(quantity)) {
      alert("수량을 0보다 큰 숫자로 입력하세요. (소수점 6자리까지)");
      return;
    }
    if (foreign && !(Number(buyRate) > 0)) {
      alert("매수 환율을 입력하세요.");
      return;
    }
    if (!(buyPriceKrw > 0)) {
      alert("매수가를 0보다 큰 숫자로 입력하세요.");
      return;
    }

    if (!isValidFee(fee)) {
      alert("수수료는 0 이상의 정수(원)로 입력하세요.");
      return;
    }

    const request = {
      stockName: stockName.trim(),
      ticker,
      quantity: Number(quantity),
      buyPrice: Math.round(buyPriceKrw),
      buyExchangeRate: foreign ? exactRate : null,
      fee: Number(fee),
      tradedDate: tradedDate || null,
      currentPrice: quote?.priceKrw != null ? Math.round(quote.priceKrw) : null,
    };

    setSaving(true);
    try {
      if (editingStock) {
        await api.put(`/api/stocks/${editingStock.id}`, request);
        onSaved(null);
      } else {
        const { data } = await api.post("/api/stocks", request);
        onSaved(
          data.merged
            ? `이미 보유 중인 종목이라 합산했습니다.\n보유 ${shares(data.quantity)}주 · 평균 매수가 ${won(data.averagePrice)}`
            : null
        );
      }
    } catch (error) {
      alert(getErrorMessage(error, editingStock ? "수정에 실패했습니다." : "종목 추가에 실패했습니다."));
    } finally {
      setSaving(false);
    }
  };

  const willMerge = !editingStock && ticker && heldTickers.has(ticker);

  return (
    <div className={styles.card}>
      <div className={styles.title}>{editingStock ? "종목 수정" : "종목 매수"}</div>

      <div className={styles.grid}>
        <div className={styles.field}>
          <label className={styles.fieldLabel}>종목명</label>
          <input
            className={styles.input}
            list="ticker-options"
            placeholder="종목명, 종목코드, 티커"
            value={stockName}
            onChange={(e) => handleNameChange(e.target.value)}
            onBlur={() => {
              if (!ticker && stockName.trim()) lookup(stockName);
            }}
            onKeyDown={(e) => {
              if (e.key === "Enter") lookup(stockName);
            }}
          />
          <datalist id="ticker-options">
            {tickers.map((t) => (
              <option key={t.ticker} value={t.name}>
                {t.ticker} · {t.market}
              </option>
            ))}
          </datalist>
        </div>

        <div className={styles.field}>
          <label className={styles.fieldLabel}>수량</label>
          <input
            className={styles.input}
            type="number"
            min="0"
            step="any"
            placeholder="예: 10, 0.5"
            value={quantity}
            onChange={(e) => update({ quantity: e.target.value })}
          />
        </div>

        {foreign ? (
          <>
            <div className={styles.field}>
              <label className={styles.fieldLabel}>매수가 ($)</label>
              <input
                className={styles.input}
                type="number"
                min="0"
                step="0.01"
                placeholder="예: 185.50"
                value={buyPriceUsd}
                onChange={(e) => update({ buyPriceUsd: e.target.value })}
              />
            </div>
            <div className={styles.field}>
              <label className={styles.fieldLabel}>매수 환율 (원/$)</label>
              <input
                className={styles.input}
                type="number"
                min="0"
                step="0.01"
                placeholder="매수 당시 환율"
                value={buyRate}
                onChange={(e) => update({ buyRate: e.target.value })}
              />
            </div>
          </>
        ) : (
          <div className={styles.field}>
            <label className={styles.fieldLabel}>매수가 (원)</label>
            <input
              className={styles.input}
              type="number"
              min="1"
              placeholder="매수가"
              value={buyPrice}
              onChange={(e) => update({ buyPrice: e.target.value })}
            />
          </div>
        )}

        {!editingStock && (
          <div className={styles.field}>
            <label className={styles.fieldLabel}>매수일</label>
            <input
              className={styles.input}
              type="date"
              max={today()}
              value={tradedDate}
              onChange={(e) => update({ tradedDate: e.target.value })}
            />
          </div>
        )}

        <div className={styles.field}>
          <label className={styles.fieldLabel}>
            {editingStock ? "누적 매수 수수료 (원)" : "매수 수수료 (원)"}
          </label>
          <input
            className={styles.input}
            type="number"
            min="0"
            step="1"
            placeholder="0"
            value={fee}
            onChange={(e) => update({ fee: e.target.value })}
          />
        </div>
      </div>

      <div className={styles.info}>
        {lookingUp ? (
          <span className={styles.muted}>현재가 조회 중…</span>
        ) : ticker ? (
          <>
            <span className={styles.tickerBadge}>{ticker}</span>
            <span>
              현재가 <strong>{won(quote?.priceKrw)}</strong>
              {quote?.priceUsd != null && (
                <span className={styles.muted}>
                  {" "}({dollar(quote.priceUsd)} · 환율 {fxRate(quote.exchangeRate)})
                </span>
              )}
            </span>
            {foreign && buyPriceKrw > 0 && (
              <span className={styles.muted}>원화 매수가 {won(buyPriceKrw)}</span>
            )}
            {foreign && tradedDate && tradedDate < today() && (
              <span className={styles.notice}>매수일 당시 환율인지 확인하세요</span>
            )}
            {willMerge && (
              <span className={styles.notice}>
                이미 보유 중 · 추가 매수로 평균 매수가가 다시 계산됩니다
              </span>
            )}
          </>
        ) : (
          <span className={styles.muted}>
            목록에 없는 종목은 한국은 6자리 종목코드(예: 454910), 미국은 영문 이름이나 티커로
            찾을 수 있습니다.
          </span>
        )}
      </div>

      <div className={styles.actions}>
        {editingStock && (
          <button className={styles.cancel} onClick={onCancel}>
            취소
          </button>
        )}
        <button className={styles.submit} onClick={submit} disabled={saving || lookingUp}>
          <Icon name={editingStock ? "edit" : "plus"} size={14} />
          {editingStock ? "수정 완료" : "매수 추가"}
        </button>
      </div>
    </div>
  );
}

export default StockForm;
