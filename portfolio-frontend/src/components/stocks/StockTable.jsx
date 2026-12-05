import Icon from "../common/Icon.jsx";
import styles from "./StockTable.module.css";

function StockTable({ stocks, memberId, onEdit, onDelete }) {
  return (
    <div className={styles.card}>
      {stocks.length === 0 ? (
        <div className={styles.empty}>보유 중인 종목이 없습니다.</div>
      ) : (
        <div className={styles.scroll}>
          <table className={styles.table}>
            <thead>
              <tr>
                <th>종목명</th>
                <th>티커</th>
                <th>매수가</th>
                <th>현재가</th>
                <th>수량</th>
                <th>투자금액</th>
                <th>평가금액</th>
                <th>손익</th>
                <th>수익률</th>
                <th>관리</th>
              </tr>
            </thead>

            <tbody>
              {stocks.map((stock) => {
                const isRise = stock.profit >= 0;

                return (
                  <tr key={stock.id}>
                    <td className={`${styles.nameCell} ${styles.name}`}>
                      {stock.stockName}
                    </td>
                    <td className={styles.ticker}>{stock.ticker}</td>
                    <td className="num">{stock.buyPrice?.toLocaleString()}</td>
                    <td className="num">{stock.currentPrice?.toLocaleString()}</td>
                    <td className="num">{stock.quantity?.toLocaleString()}</td>
                    <td className="num">{stock.investment?.toLocaleString()}</td>
                    <td className="num">{stock.currentValue?.toLocaleString()}</td>
                    <td className={`num ${isRise ? styles.rise : styles.fall}`}>
                      {isRise ? "+" : ""}
                      {stock.profit.toLocaleString()}
                    </td>
                    <td className={`num ${isRise ? styles.rise : styles.fall}`}>
                      {isRise ? "+" : ""}
                      {stock.profitRate?.toFixed(2)}%
                    </td>
                    <td className={styles.actionsCell}>
                      {memberId && (
                        <div className={styles.actions}>
                          <button
                            className={styles.iconBtn}
                            onClick={() => onEdit(stock)}
                            aria-label="수정"
                          >
                            <Icon name="edit" size={14} />
                          </button>

                          <button
                            className={`${styles.iconBtn} ${styles.iconBtnDanger}`}
                            onClick={() => onDelete(stock.id)}
                            aria-label="삭제"
                          >
                            <Icon name="trash" size={14} />
                          </button>
                        </div>
                      )}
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
