import { useEffect, useState } from "react";
import api, { getErrorMessage } from "../../api.js";
import { dollar, fxRate, number, signedWon, won } from "../../format.js";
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
  const validQty = Number.isInteger(qty) && qty > 0 && qty <= stock.quantity;
  const expectedProfit =
    validQty && priceKrw > 0 ? (Math.round(priceKrw) - stock.buyPrice) * qty : null;

  const submit = async () => {
    if (!validQty) {
      alert(`매도 수량을 1~${stock.quantity}주 사이로 입력하세요.`);
      return;
    }
    if (!(priceKrw > 0)) {
      alert("매도가를 입력하세요.");
      return;
    }

    setSaving(true);
    try {
      const { data } = await api.post(`/api/stocks/${stock.id}/sell`, {
        quantity: qty,
        price: Math.round(priceKrw),
        exchangeRate: foreign ? Number(rate) : null,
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
              보유 {number(stock.quantity)}주 · 평균 매수가 {won(stock.buyPrice)}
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
                min="1"
                max={stock.quantity}
                step="1"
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
