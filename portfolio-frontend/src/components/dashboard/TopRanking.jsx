import styles from "./TopRanking.module.css";

function TopRanking({ topStocks }) {
  return (
    <div className={styles.card}>
      <div className={styles.title}>🏆 수익률 TOP 3</div>

      {topStocks.length === 0 ? (
        <div className={styles.empty}>보유 종목이 없습니다.</div>
      ) : (
        <div className={styles.list}>
          {topStocks.map((stock, index) => (
            <div key={stock.id} className={styles.row}>
              <span
                className={`${styles.badge} ${index === 0 ? styles.badgeFirst : ""}`}
              >
                {index + 1}
              </span>

              <span className={styles.name}>{stock.stockName}</span>

              <span
                className={`${styles.rate} num ${
                  stock.profitRate >= 0 ? styles.rise : styles.fall
                }`}
              >
                {stock.profitRate >= 0 ? "+" : ""}
                {stock.profitRate.toFixed(2)}%
              </span>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

export default TopRanking;
