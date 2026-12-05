import { useState } from "react";
import styles from "./AuthScreen.module.css";

function AuthScreen({
  email,
  setEmail,
  password,
  setPassword,
  name,
  setName,
  onSignup,
  loginEmail,
  setLoginEmail,
  loginPassword,
  setLoginPassword,
  onLogin,
}) {
  const [tab, setTab] = useState("login");

  return (
    <div className={styles.screen}>
      <div className={styles.card}>
        <div className={styles.brand}>
          <span className={styles.logo}>P</span>
          <span className={styles.title}>Stock Portfolio</span>
        </div>

        <p className={styles.subtitle}>로그인하고 내 포트폴리오를 관리하세요</p>

        <div className={styles.tabs}>
          <button
            className={`${styles.tab} ${tab === "login" ? styles.tabActive : ""}`}
            onClick={() => setTab("login")}
          >
            로그인
          </button>
          <button
            className={`${styles.tab} ${tab === "signup" ? styles.tabActive : ""}`}
            onClick={() => setTab("signup")}
          >
            회원가입
          </button>
        </div>

        {tab === "login" ? (
          <div className={styles.form}>
            <input
              className={styles.input}
              placeholder="이메일"
              value={loginEmail}
              onChange={(e) => setLoginEmail(e.target.value)}
            />

            <input
              className={styles.input}
              type="password"
              placeholder="비밀번호"
              value={loginPassword}
              onChange={(e) => setLoginPassword(e.target.value)}
            />

            <button className={styles.submit} onClick={onLogin}>
              로그인
            </button>
          </div>
        ) : (
          <div className={styles.form}>
            <input
              className={styles.input}
              placeholder="이메일"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
            />

            <input
              className={styles.input}
              type="password"
              placeholder="비밀번호"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
            />

            <input
              className={styles.input}
              placeholder="이름"
              value={name}
              onChange={(e) => setName(e.target.value)}
            />

            <button className={styles.submit} onClick={onSignup}>
              회원가입
            </button>
          </div>
        )}
      </div>
    </div>
  );
}

export default AuthScreen;
