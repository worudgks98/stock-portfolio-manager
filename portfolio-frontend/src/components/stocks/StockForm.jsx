import { useRef, useState } from "react";
import api, { getErrorMessage } from "../../api.js";
import { dollar, fxRate, won } from "../../format.js";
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
  };
}

function StockForm({ tickers, heldTickers, editingStock, onSaved, onCancel }) {
  const [form, setForm] = useState(() => initialState(editingStock));
  const [lookingUp, setLookingUp] = useState(false);
  const [saving, setSaving] = useState(false);
  const latestLookup = useRef("");

  const { stockName, ticker, quote, quantity, buyPrice, buyPriceUsd, buyRate } = form;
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
      let foundTicker = local?.ticker;
      if (!foundTicker) {
        const response = await api.get("/api/stocks/ticker", { params: { stockName: name } });
        foundTicker = response.data;
      }
      if (latestLookup.current !== name) return;

      update({
        ticker: foundTicker,
        stockName: local?.name ?? name,
        quote: null,
      });

      const quoteResponse = await api.get(
        `/api/stocks/quote/${encodeURIComponent(foundTicker)}`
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
        alert("등록되지 않은 종목입니다. 목록에서 골라 주세요.");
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

  const buyPriceKrw = foreign
    ? Number(buyPriceUsd) * Number(buyRate)
    : Number(buyPrice);

  const submit = async () => {
    if (!ticker) {
      alert("등록된 종목명을 입력해 티커를 조회하세요.");
      return;
    }
    if (!Number.isInteger(Number(quantity)) || Number(quantity) <= 0) {
      alert("수량을 1 이상의 정수로 입력하세요.");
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

    const request = {
      stockName: stockName.trim(),
      ticker,
      quantity: Number(quantity),
      buyPrice: Math.round(buyPriceKrw),
      buyExchangeRate: foreign ? Number(buyRate) : null,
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
            ? `이미 보유 중인 종목이라 합산했습니다.\n보유 ${data.quantity.toLocaleString()}주 · 평균 매수가 ${won(data.averagePrice)}`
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
            placeholder="예: 삼성전자, Apple"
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
            min="1"
            step="1"
            placeholder="수량"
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
            {willMerge && (
              <span className={styles.notice}>
                이미 보유 중 · 추가 매수로 평균 매수가가 다시 계산됩니다
              </span>
            )}
          </>
        ) : (
          <span className={styles.muted}>
            종목명을 입력하거나 목록에서 고르면 현재가를 자동으로 불러옵니다.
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
