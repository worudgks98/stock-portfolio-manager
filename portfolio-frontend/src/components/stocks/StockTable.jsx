import { dollar, fxRate, number, percent, shares, signedWon } from "../../format.js";
import Icon from "../common/Icon.jsx";
import styles from "./StockTable.module.css";

function toneClass(value) {
  if (value > 0) return styles.rise;
  if (value < 0) return styles.fall;
  return "";
}

function StockTable({ stocks, onEdit, onDelete, onSell, emptyMessage }) {
  return (
    <div className={styles.card}>
      {stocks.length === 0 ? (
        <div className={styles.empty}>{emptyMessage ?? "보유 중인 종목이 없습니다."}</div>
      ) : (
        <div className={styles.scroll}>
          <table className={styles.table}>
            <thead>
              <tr>
                <th>종목</th>
                <th>수량</th>
                <th>평균 매수가</th>
                <th>현재가</th>
                <th>투자금액</th>
                <th>평가금액</th>
                <th>손익</th>
                <th>수익률</th>
                <th>관리</th>
              </tr>
            </thead>
            <tbody>
              {stocks.map((stock) => {
                const foreign = stock.currency === "USD";
                const hasFxSplit = stock.priceProfit != null && stock.fxProfit != null;

                return (
                  <tr key={stock.id}>
                    <td className={styles.nameCell}>
                      <div className={styles.name}>{stock.stockName}</div>
                      <div className={styles.sub}>
                        {stock.ticker}
                        {foreign && <span className={styles.currencyTag}>USD</span>}
                      </div>
                    </td>
                    <td className="num">{shares(stock.quantity)}</td>
                    <td className="num">
                      <div>{number(stock.buyPrice)}</div>
                      {foreign && stock.buyPriceUsd != null && (
                        <div className={styles.sub} title="평균 매수 환율">
                          {dollar(stock.buyPriceUsd)} · {fxRate(stock.buyExchangeRate)}
                        </div>
                      )}
                    </td>
                    <td className="num">
                      <div>{number(stock.currentPrice)}</div>
                      {foreign && stock.currentPriceUsd != null && (
                        <div className={styles.sub} title="현재 환율">
                          {dollar(stock.currentPriceUsd)} · {fxRate(stock.exchangeRate)}
                        </div>
                      )}
                    </td>
                    <td className="num">{number(stock.investment)}</td>
                    <td className="num">{number(stock.currentValue)}</td>
                    <td className="num">
                      <div className={toneClass(stock.profit)}>{signedWon(stock.profit)}</div>
                      {hasFxSplit && (
                        <>
                          <div className={styles.sub}>
                            주가 <span className={toneClass(stock.priceProfit)}>{signedWon(stock.priceProfit)}</span>
                          </div>
                          <div className={styles.sub}>
                            환율 <span className={toneClass(stock.fxProfit)}>{signedWon(stock.fxProfit)}</span>
                          </div>
                        </>
                      )}
                    </td>
                    <td className={`num ${toneClass(stock.profit)}`}>
                      {percent(stock.profitRate)}
                    </td>
                    <td className={styles.actionsCell}>
                      <div className={styles.actions}>
                        <button
                          className={`${styles.iconBtn} ${styles.iconBtnSell}`}
                          onClick={() => onSell(stock)}
                          aria-label="매도"
                          title="매도"
                        >
                          <Icon name="minus" size={14} />
                        </button>
                        <button
                          className={styles.iconBtn}
                          onClick={() => onEdit(stock)}
                          aria-label="수정"
                          title="수정"
                        >
                          <Icon name="edit" size={14} />
                        </button>
                        <button
                          className={`${styles.iconBtn} ${styles.iconBtnDanger}`}
                          onClick={() => onDelete(stock.id)}
                          aria-label="삭제"
                          title="삭제 (매매 기록 없이 제거)"
                        >
                          <Icon name="trash" size={14} />
                        </button>
                      </div>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}

export default StockTable;
