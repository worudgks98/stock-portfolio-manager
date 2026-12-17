import { useEffect, useState } from "react";
import api, { getErrorMessage } from "../../api.js";
import { dollar, fxRate, isValidFee, isValidShares, shares, signedWon, today, won } from "../../format.js";
import Icon from "../common/Icon.jsx";
import styles from "./SellDialog.module.css";

function SellDialog({ stock, onClose, onSold }) {
  const foreign = stock.currency === "USD";

  const [quantity, setQuantity] = useState("");
  const [price, setPrice] = useState(String(stock.currentPrice ?? ""));
  const [priceUsd, setPriceUsd] = useState(
    stock.currentPriceUsd != null ? stock.currentPriceUsd.toFixed(2) : ""
  );
  const [rate, setRate] = useState(
    stock.exchangeRate != null ? stock.exchangeRate.toFixed(2) : ""
  );
  const [tradedDate, setTradedDate] = useState(today);
  const [fee, setFee] = useState("");
  const [tax, setTax] = useState("");
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    const onKey = (e) => {
      if (e.key === "Escape") onClose();
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [onClose]);

  const priceKrw = foreign ? Number(priceUsd) * Number(rate) : Number(price);
  const qty = Number(quantity);
  const validQty = isValidShares(quantity) && qty <= stock.quantity;
  const validFees = isValidFee(fee) && isValidFee(tax);
  // 보유분의 매수 수수료 중 이번에 파는 수량만큼의 몫 (서버 계산과 같은 기준)
  const buyFeeShare = validQty ? Math.round(((stock.buyFee ?? 0) * qty) / stock.quantity) : 0;
  const expectedProfit =
    validQty && validFees && priceKrw > 0
      ? Math.round((Math.round(priceKrw) - stock.buyPrice) * qty) -
        Number(fee) -
        Number(tax) -
        buyFeeShare
      : null;

  const submit = async () => {
    if (!validQty) {
      alert(`매도 수량을 ${shares(stock.quantity)}주 이하로 입력하세요. (소수점 6자리까지)`);
      return;
    }
    if (!(priceKrw > 0)) {
      alert("매도가를 입력하세요.");
      return;
    }

    if (!validFees) {
      alert("수수료와 세금은 0 이상의 정수(원)로 입력하세요.");
      return;
    }

    setSaving(true);
    try {
      const { data } = await api.post(`/api/stocks/${stock.id}/sell`, {
        quantity: qty,
        price: Math.round(priceKrw),
        exchangeRate: foreign ? Number(rate) : null,
        tradedDate: tradedDate || null,
        fee: Number(fee),
        tax: Number(tax),
      });
      onSold(data);
    } catch (error) {
      alert(getErrorMessage(error, "매도에 실패했습니다."));
      setSaving(false);
    }
  };

  return (
    <div className={styles.backdrop} onMouseDown={onClose}>
      <div
        className={styles.dialog}
        role="dialog"
        aria-modal="true"
        aria-label={`${stock.stockName} 매도`}
        onMouseDown={(e) => e.stopPropagation()}
      >
        <div className={styles.header}>
          <div>
            <div className={styles.title}>{stock.stockName} 매도</div>
            <div className={styles.sub}>
              보유 {shares(stock.quantity)}주 · 평균 매수가 {won(stock.buyPrice)}
            </div>
          </div>
          <button className={styles.close} onClick={onClose} aria-label="닫기">
            <Icon name="close" size={16} />
          </button>
        </div>

        <div className={styles.fields}>
          <label className={styles.field}>
            <span className={styles.label}>매도 수량</span>
            <div className={styles.row}>
              <input
                className={styles.input}
                type="number"
                min="0"
                max={stock.quantity}
                step="any"
                placeholder="수량"
                value={quantity}
                autoFocus
                onChange={(e) => setQuantity(e.target.value)}
              />
              <button
                type="button"
                className={styles.allBtn}
                onClick={() => setQuantity(String(stock.quantity))}
              >
                전량
              </button>
            </div>
          </label>

          {foreign ? (
            <>
              <label className={styles.field}>
                <span className={styles.label}>매도가 ($)</span>
                <input
                  className={styles.input}
                  type="number"
                  min="0"
                  step="0.01"
                  value={priceUsd}
                  onChange={(e) => setPriceUsd(e.target.value)}
                />
              </label>
              <label className={styles.field}>
                <span className={styles.label}>매도 환율 (원/$)</span>
                <input
                  className={styles.input}
                  type="number"
                  min="0"
                  step="0.01"
                  value={rate}
                  onChange={(e) => setRate(e.target.value)}
                />
              </label>
            </>
          ) : (
            <label className={styles.field}>
              <span className={styles.label}>매도가 (원)</span>
              <input
                className={styles.input}
                type="number"
                min="1"
                value={price}
                onChange={(e) => setPrice(e.target.value)}
              />
            </label>
          )}

          <label className={styles.field}>
            <span className={styles.label}>매도일</span>
            <input
              className={styles.input}
              type="date"
              max={today()}
              value={tradedDate}
              onChange={(e) => setTradedDate(e.target.value)}
            />
          </label>
          <label className={styles.field}>
            <span className={styles.label}>매도 수수료 (원)</span>
            <input
              className={styles.input}
              type="number"
              min="0"
              step="1"
              placeholder="0"
              value={fee}
              onChange={(e) => setFee(e.target.value)}
            />
          </label>
          <label className={styles.field}>
            <span className={styles.label}>세금 (원)</span>
            <input
              className={styles.input}
              type="number"
              min="0"
              step="1"
              placeholder="0"
              value={tax}
              onChange={(e) => setTax(e.target.value)}
            />
          </label>
        </div>

        <div className={styles.summary}>
          {foreign && (
            <div className={styles.summaryRow}>
              <span>원화 매도가</span>
              <span className="num">
                {priceKrw > 0 ? won(priceKrw) : "-"}
                {priceUsd && rate && (
                  <span className={styles.sub}>
                    {" "}({dollar(Number(priceUsd))} × {fxRate(Number(rate))})
                  </span>
                )}
              </span>
            </div>
          )}
          {buyFeeShare > 0 && (
            <div className={styles.summaryRow}>
              <span>매수 수수료 반영</span>
              <span className="num">-{won(buyFeeShare)}</span>
            </div>
          )}
          <div className={styles.summaryRow}>
            <span>예상 실현손익</span>
            <strong
              className={`num ${
                expectedProfit > 0 ? styles.rise : expectedProfit < 0 ? styles.fall : ""
              }`}
            >
              {expectedProfit === null ? "-" : signedWon(expectedProfit)}
            </strong>
          </div>
        </div>

        <div className={styles.actions}>
          <button className={styles.cancel} onClick={onClose}>
            취소
          </button>
          <button className={styles.submit} onClick={submit} disabled={saving}>
            매도하기
          </button>
        </div>
      </div>
    </div>
  );
}

export default SellDialog;
