import Icon from "../common/Icon.jsx";
import styles from "./SummaryCards.module.css";

function SummaryCards({ totalInvestment, totalCurrentValue, totalProfit }) {
  const isRise = totalProfit >= 0;

  return (
    <div className={styles.grid}>
      <div className={styles.card}>
        <div className={styles.label}>총 투자금액</div>
        <div className={`${styles.value} num`}>
          {totalInvestment.toLocaleString()}원
        </div>
      </div>

      <div className={styles.card}>
        <div className={styles.label}>총 평가금액</div>
        <div className={`${styles.value} num`}>
          {totalCurrentValue.toLocaleString()}원
        </div>
      </div>

      <div className={styles.card}>
        <div className={styles.label}>총 손익</div>
        <div
          className={`${styles.value} num ${styles.delta} ${
            isRise ? styles.rise : styles.fall
          }`}
        >
          <Icon name={isRise ? "up" : "down"} size={18} strokeWidth={2.5} />
          {Math.abs(totalProfit).toLocaleString()}원
        </div>
      </div>
    </div>
  );
}

export default SummaryCards;
