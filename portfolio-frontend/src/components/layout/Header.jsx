import Icon from "../common/Icon.jsx";
import styles from "./Header.module.css";

function Header({ memberName, onLogout }) {
  return (
    <header className={styles.header}>
      <div className={styles.brand}>
        <span className={styles.logo}>P</span>
        <span>Stock Portfolio</span>
      </div>

      <div className={styles.user}>
        <span className={styles.name}>
          <strong>{memberName}</strong>님<span className={styles.greeting}>, 반갑습니다</span>
        </span>

        <button className={styles.logoutBtn} onClick={onLogout}>
          <Icon name="logout" size={14} />
          로그아웃
        </button>
      </div>
    </header>
  );
}

export default Header;
