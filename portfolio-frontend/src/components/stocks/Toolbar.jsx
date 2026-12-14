import { clock } from "../../format.js";
import Icon from "../common/Icon.jsx";
import styles from "./Toolbar.module.css";

function Toolbar({
  keyword,
  setKeyword,
  onSearch,
  onShowAll,
  sortByRate,
  onToggleSort,
  onRefreshPrices,
  refreshing,
  lastUpdated,
}) {
  return (
    <div className={styles.wrap}>
      <div className={styles.bar}>
        <div className={styles.searchWrap}>
          <span className={styles.searchIcon}>
            <Icon name="search" size={16} />
          </span>
          <input
            className={styles.searchInput}
            placeholder="종목명 또는 티커 검색"
            value={keyword}
            onChange={(e) => setKeyword(e.target.value)}
            onKeyDown={(e) => {
              if (e.key === "Enter") onSearch();
            }}
          />
        </div>

        <div className={styles.pillGroup}>
          <button className={styles.pill} onClick={onSearch}>
            <Icon name="search" size={14} />
            검색
          </button>
          <button className={styles.pill} onClick={onShowAll}>
            <Icon name="list" size={14} />
            전체보기
          </button>
          <button
            className={`${styles.pill} ${sortByRate ? styles.pillActive : ""}`}
            onClick={onToggleSort}
            aria-pressed={sortByRate}
          >
            <Icon name="sort" size={14} />
            수익률순 정렬
          </button>
          <button
            className={`${styles.pill} ${styles.pillPrimary}`}
            onClick={onRefreshPrices}
            disabled={refreshing}
          >
            <Icon name="refresh" size={14} className={refreshing ? styles.spin : undefined} />
            현재가 갱신
          </button>
        </div>
      </div>

      <div className={styles.status}>
        <Icon name="clock" size={13} />
        현재가는 10분마다 자동 갱신됩니다
        {lastUpdated && <> · 마지막 갱신 {clock(lastUpdated)}</>}
      </div>
    </div>
  );
}

export default Toolbar;
