import Icon from "../common/Icon.jsx";
import { percent } from "../../format.js";
import styles from "./SummaryCards.module.css";

function Delta({ value }) {
  const isRise = value >= 0;
  return (
    <div className={`${styles.value} num ${styles.delta} ${isRise ? styles.rise : styles.fall}`}>
      {value !== 0 && <Icon name={isRise ? "up" : "down"} size={18} strokeWidth={2.5} />}
      {Math.abs(value).toLocaleString()}원
    </div>
  );
}

function SummaryCards({ totalInvestment, totalCurrentValue, totalProfit, realizedProfit }) {
  const profitRate = totalInvestment === 0 ? 0 : (totalProfit / totalInvestment) * 100;

  return (
    <div className={styles.grid}>
      <div className={styles.card}>
        <div className={styles.label}>총 투자금액</div>
        <div className={`${styles.value} num`}>{totalInvestment.toLocaleString()}원</div>
      </div>

      <div className={styles.card}>
        <div className={styles.label}>총 평가금액</div>
        <div className={`${styles.value} num`}>{totalCurrentValue.toLocaleString()}원</div>
      </div>

      <div className={styles.card}>
        <div className={styles.label}>평가손익</div>
        <Delta value={totalProfit} />
        <div className={`${styles.sub} num`}>{percent(profitRate)}</div>
      </div>

      <div className={styles.card}>
        <div className={styles.label}>실현손익</div>
        <Delta value={realizedProfit} />
        <div className={styles.sub}>매도로 확정된 손익</div>
      </div>
    </div>
  );
}

export default SummaryCards;
