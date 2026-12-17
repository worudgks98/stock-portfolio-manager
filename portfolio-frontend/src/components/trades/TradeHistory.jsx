import { useState } from "react";
import { dateTime, dollar, fxRate, number, shares, signedWon } from "../../format.js";
import styles from "./TradeHistory.module.css";

const PAGE = 10;

function toneClass(value) {
  if (value > 0) return styles.rise;
  if (value < 0) return styles.fall;
  return "";
}

function TradeHistory({ trades }) {
  const [filter, setFilter] = useState("ALL");
  const [limit, setLimit] = useState(PAGE);

  const filtered = filter === "ALL" ? trades : trades.filter((t) => t.type === filter);
  const visible = filtered.slice(0, limit);

  const changeFilter = (next) => {
    setFilter(next);
    setLimit(PAGE);
  };

  return (
    <div className={styles.card}>
      <div className={styles.header}>
        <div className={styles.title}>매매 기록</div>
        <div className={styles.segment}>
          {[
            ["ALL", "전체"],
            ["BUY", "매수"],
            ["SELL", "매도"],
          ].map(([key, label]) => (
            <button
              key={key}
              className={filter === key ? styles.active : ""}
              onClick={() => changeFilter(key)}
            >
              {label}
            </button>
          ))}
        </div>
      </div>

      {filtered.length === 0 ? (
        <div className={styles.empty}>
          {trades.length === 0
            ? "아직 매매 기록이 없습니다. 매수하거나 매도하면 여기에 기록됩니다."
            : "해당하는 기록이 없습니다."}
        </div>
      ) : (
        <>
          <div className={styles.scroll}>
            <table className={styles.table}>
              <thead>
                <tr>
                  <th>일시</th>
                  <th>구분</th>
                  <th>종목</th>
                  <th>수량</th>
                  <th>체결가</th>
                  <th>거래금액</th>
                  <th>수수료·세금</th>
                  <th>실현손익</th>
                </tr>
              </thead>
              <tbody>
                {visible.map((trade) => (
                  <tr key={trade.id}>
                    <td className={styles.left}>{dateTime(trade.tradedAt)}</td>
                    <td className={styles.left}>
                      <span
                        className={`${styles.badge} ${
                          trade.type === "BUY" ? styles.badgeBuy : styles.badgeSell
                        }`}
                      >
                        {trade.type === "BUY" ? "매수" : "매도"}
                      </span>
                    </td>
                    <td className={styles.left}>
                      <div className={styles.name}>{trade.stockName}</div>
                      <div className={styles.sub}>{trade.ticker}</div>
                    </td>
                    <td className="num">{shares(trade.quantity)}</td>
                    <td className="num">
                      <div>{number(trade.price)}</div>
                      {trade.priceUsd != null && (
                        <div className={styles.sub}>
                          {dollar(trade.priceUsd)} · {fxRate(trade.exchangeRate)}
                        </div>
                      )}
                    </td>
                    <td className="num">{number(trade.amount)}</td>
                    <td className="num">
                      {trade.fee == null && trade.tax == null
                        ? "-"
                        : number((trade.fee ?? 0) + (trade.tax ?? 0))}
                    </td>
                    <td className={`num ${toneClass(trade.realizedProfit)}`}>
                      {trade.realizedProfit == null ? "-" : signedWon(trade.realizedProfit)}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          {filtered.length > limit && (
            <button className={styles.more} onClick={() => setLimit((l) => l + PAGE)}>
              더 보기 ({filtered.length - limit}건)
            </button>
          )}
        </>
      )}
    </div>
  );
}

export default TradeHistory;
