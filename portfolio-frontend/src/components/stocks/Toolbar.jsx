import Icon from "../common/Icon.jsx";
import styles from "./Toolbar.module.css";

function Toolbar({
  keyword,
  setKeyword,
  onSearch,
  onShowAll,
  onSortByProfitRate,
  onRefreshPrices,
}) {
  return (
    <div className={styles.bar}>
      <div className={styles.searchWrap}>
        <span className={styles.searchIcon}>
          <Icon name="search" size={16} />
        </span>

        <input
          className={styles.searchInput}
          placeholder="종목 검색"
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

        <button className={styles.pill} onClick={onSortByProfitRate}>
          <Icon name="sort" size={14} />
          수익률순 정렬
        </button>

        <button className={`${styles.pill} ${styles.pillPrimary}`} onClick={onRefreshPrices}>
          <Icon name="refresh" size={14} />
          현재가 갱신
        </button>
      </div>
    </div>
  );
}

export default Toolbar;
