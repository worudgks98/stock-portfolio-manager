import Icon from "../common/Icon.jsx";
import styles from "./StockForm.module.css";

function StockForm({
  stockName,
  setStockName,
  buyPrice,
  setBuyPrice,
  currentPrice,
  quantity,
  setQuantity,
  editingId,
  onLoadTicker,
  onAdd,
  onUpdate,
}) {
  return (
    <div className={styles.card}>
      <div className={styles.title}>{editingId ? "종목 수정" : "종목 추가"}</div>

      <div className={styles.grid}>
        <div className={styles.field}>
          <label className={styles.fieldLabel}>종목명</label>
          <input
            className={styles.input}
            placeholder="예: 삼성전자"
            value={stockName}
            onChange={(e) => setStockName(e.target.value)}
            onBlur={onLoadTicker}
          />
        </div>

        <div className={styles.field}>
          <label className={styles.fieldLabel}>매수가</label>
          <input
            className={styles.input}
            placeholder="매수가"
            value={buyPrice}
            onChange={(e) => setBuyPrice(e.target.value)}
          />
        </div>

        <div className={styles.field}>
          <label className={styles.fieldLabel}>현재가</label>
          <input
            className={`${styles.input} ${styles.inputReadOnly}`}
            placeholder="자동 조회"
            value={currentPrice}
            readOnly
          />
        </div>

        <div className={styles.field}>
          <label className={styles.fieldLabel}>수량</label>
          <input
            className={styles.input}
            placeholder="수량"
            value={quantity}
            onChange={(e) => setQuantity(e.target.value)}
          />
        </div>
      </div>

      <div className={styles.actions}>
        {editingId ? (
          <button className={styles.submit} onClick={onUpdate}>
            <Icon name="edit" size={14} />
            수정 완료
          </button>
        ) : (
          <button className={styles.submit} onClick={onAdd}>
            <Icon name="plus" size={14} />
            종목 추가
          </button>
        )}
      </div>
    </div>
  );
}

export default StockForm;
