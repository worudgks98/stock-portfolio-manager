import { useCallback, useEffect, useMemo, useState } from "react";
import api, { getErrorMessage } from "./api.js";
import Header from "./components/layout/Header.jsx";
import AuthScreen from "./components/auth/AuthScreen.jsx";
import SummaryCards from "./components/dashboard/SummaryCards.jsx";
import TopRanking from "./components/dashboard/TopRanking.jsx";
import AllocationChart from "./components/dashboard/AllocationChart.jsx";
import ProfitChart from "./components/dashboard/ProfitChart.jsx";
import HistoryChart from "./components/dashboard/HistoryChart.jsx";
import Toolbar from "./components/stocks/Toolbar.jsx";
import StockForm from "./components/stocks/StockForm.jsx";
import StockTable from "./components/stocks/StockTable.jsx";
import SellDialog from "./components/stocks/SellDialog.jsx";
import TradeHistory from "./components/trades/TradeHistory.jsx";
import { shares, signedWon } from "./format.js";
import styles from "./App.module.css";

// 서버가 10분마다 시세를 갱신하므로 화면은 1분마다 다시 불러온다.
const POLL_INTERVAL_MS = 60_000;

function App() {
  // undefined: 로그인 여부 확인 중, null: 로그아웃 상태
  const [member, setMember] = useState(undefined);

  const [stocks, setStocks] = useState([]);
  const [trades, setTrades] = useState([]);
  const [history, setHistory] = useState([]);
  const [historyDays, setHistoryDays] = useState(30);
  const [tickers, setTickers] = useState([]);

  const [editingStock, setEditingStock] = useState(null);
  const [sellingStock, setSellingStock] = useState(null);
  const [formKey, setFormKey] = useState(0);

  const [keyword, setKeyword] = useState("");
  const [appliedKeyword, setAppliedKeyword] = useState("");
  const [sortByRate, setSortByRate] = useState(false);
  const [refreshing, setRefreshing] = useState(false);

  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [name, setName] = useState("");
  const [loginEmail, setLoginEmail] = useState("");
  const [loginPassword, setLoginPassword] = useState("");

  // 다음 사용자에게 이전 계정의 데이터가 보이지 않도록 모두 비운다.
  const clearSession = useCallback(() => {
    setMember(null);
    setStocks([]);
    setTrades([]);
    setHistory([]);
    setEditingStock(null);
    setSellingStock(null);
    setKeyword("");
    setAppliedKeyword("");
  }, []);

  // 세션이 만료되면(401) 로그인 화면으로 돌려보낸다.
  useEffect(() => {
    const id = api.interceptors.response.use(
      (response) => response,
      (error) => {
        const url = error.config?.url ?? "";
        if (error.response?.status === 401 && !url.includes("/api/members/login")) {
          clearSession();
        }
        return Promise.reject(error);
      }
    );
    return () => api.interceptors.response.eject(id);
  }, [clearSession]);

  const loadStocks = useCallback(() => {
    return api
      .get("/api/stocks")
      .then((response) => setStocks(response.data))
      .catch((error) => {
        if (error.response?.status !== 401) {
          console.warn(getErrorMessage(error, "종목을 불러오지 못했습니다."));
        }
      });
  }, []);

  const loadTrades = useCallback(() => {
    return api
      .get("/api/trades")
      .then((response) => setTrades(response.data))
      .catch(() => {});
  }, []);

  const loadHistory = useCallback((days) => {
    return api
      .get("/api/dashboard/history", { params: { days } })
      .then((response) => setHistory(response.data))
      .catch(() => {});
  }, []);

  // 새로고침 시 서버 세션으로 로그인 상태 복원
  useEffect(() => {
    api
      .get("/api/members/me")
      .then((response) => setMember(response.data))
      .catch(() => setMember(null));

    api
      .get("/api/stocks/tickers")
      .then((response) => setTickers(response.data))
      .catch(() => {});
  }, []);

  useEffect(() => {
    if (!member) return;
    loadStocks();
    loadTrades();
  }, [member, loadStocks, loadTrades]);

  useEffect(() => {
    if (!member) return;
    loadHistory(historyDays);
  }, [member, historyDays, loadHistory]);

  // 자동 갱신: 탭이 보이는 동안 주기적으로 다시 불러오기
  useEffect(() => {
    if (!member) return;
    const timer = setInterval(() => {
      if (document.visibilityState === "visible") {
        loadStocks();
        loadHistory(historyDays);
      }
    }, POLL_INTERVAL_MS);
    return () => clearInterval(timer);
  }, [member, historyDays, loadStocks, loadHistory]);

  const reloadAll = () => {
    loadStocks();
    loadTrades();
    loadHistory(historyDays);
  };

  const resetForm = () => {
    setEditingStock(null);
    setFormKey((k) => k + 1);
  };

  const handleSaved = (message) => {
    if (message) alert(message);
    resetForm();
    reloadAll();
  };

  const handleSold = (result) => {
    setSellingStock(null);
    alert(
      `매도 완료 · 실현손익 ${signedWon(result.realizedProfit)}` +
        (result.remainingQuantity > 0
          ? `\n남은 수량 ${shares(result.remainingQuantity)}주`
          : "\n전량 매도되어 보유 목록에서 제외했습니다.")
    );
    if (editingStock?.id === sellingStock?.id) resetForm();
    reloadAll();
  };

  const deleteStock = (id) => {
    if (
      !window.confirm(
        "이 종목을 삭제할까요?\n매매 기록 없이 보유 목록에서만 지웁니다. 판 경우에는 '매도'를 이용하세요."
      )
    ) {
      return;
    }
    api
      .delete(`/api/stocks/${id}`)
      .then(() => {
        if (editingStock?.id === id) resetForm();
        reloadAll();
      })
      .catch((error) => alert(getErrorMessage(error, "삭제에 실패했습니다.")));
  };

  const editStock = (stock) => {
    setEditingStock(stock);
    window.scrollTo({ top: document.getElementById("stock-form")?.offsetTop - 16 || 0, behavior: "smooth" });
  };

  const refreshPrices = () => {
    setRefreshing(true);
    api
      .post("/api/stocks/refresh")
      .then((response) => {
        const { updated } = response.data;
        if (updated < stocks.length) {
          alert(`가격 갱신: ${updated}/${stocks.length}개 성공 (일부 종목은 조회에 실패했습니다)`);
        }
        reloadAll();
      })
      .catch((error) => alert(getErrorMessage(error, "가격 갱신에 실패했습니다.")))
      .finally(() => setRefreshing(false));
  };

  const signup = () => {
    api
      .post("/api/members", { email, password, name })
      .then(() => {
        alert("회원가입 성공! 로그인해 주세요.");
        setEmail("");
        setPassword("");
        setName("");
      })
      .catch((error) => alert(getErrorMessage(error, "회원가입에 실패했습니다.")));
  };

  const login = () => {
    api
      .post("/api/members/login", {
        email: loginEmail,
        password: loginPassword,
      })
      .then((response) => {
        setLoginEmail("");
        setLoginPassword("");
        setMember(response.data);
      })
      .catch((error) => alert(getErrorMessage(error, "로그인에 실패했습니다.")));
  };

  const logout = () => {
    api
      .post("/api/members/logout")
      .catch(() => {})
      .finally(clearSession);
  };

  // 검색·정렬은 화면에서만 적용 (대시보드 합계는 항상 전체 기준)
  const visibleStocks = useMemo(() => {
    const q = appliedKeyword.trim().toLowerCase();
    const filtered = q
      ? stocks.filter(
          (s) =>
            s.stockName?.toLowerCase().includes(q) || s.ticker?.toLowerCase().includes(q)
        )
      : stocks;
    return sortByRate
      ? [...filtered].sort((a, b) => b.profitRate - a.profitRate)
      : filtered;
  }, [stocks, appliedKeyword, sortByRate]);

  const heldTickers = useMemo(() => new Set(stocks.map((s) => s.ticker)), [stocks]);

  const lastUpdated = useMemo(
    () =>
      stocks.reduce(
        (latest, s) =>
          s.priceUpdatedAt && (!latest || s.priceUpdatedAt > latest) ? s.priceUpdatedAt : latest,
        null
      ),
    [stocks]
  );

  const totalInvestment = stocks.reduce((sum, stock) => sum + stock.investment, 0);
  const totalCurrentValue = stocks.reduce((sum, stock) => sum + stock.currentValue, 0);
  const totalProfit = stocks.reduce((sum, stock) => sum + stock.profit, 0);
  const realizedProfit = trades.reduce((sum, trade) => sum + (trade.realizedProfit ?? 0), 0);

  const topStocks = [...stocks]
    .sort((a, b) => b.profitRate - a.profitRate)
    .slice(0, 3);

  const chartData = stocks.map((stock) => ({
    name: stock.stockName,
    value: stock.currentValue,
  }));

  const profitChartData = stocks.map((stock) => ({
    name: stock.stockName,
    profit: stock.profit,
  }));

  if (member === undefined) {
    return null;
  }

  if (!member) {
    return (
      <AuthScreen
        email={email}
        setEmail={setEmail}
        password={password}
        setPassword={setPassword}
        name={name}
        setName={setName}
        onSignup={signup}
        loginEmail={loginEmail}
        setLoginEmail={setLoginEmail}
        loginPassword={loginPassword}
        setLoginPassword={setLoginPassword}
        onLogin={login}
      />
    );
  }

  return (
    <div className={styles.page}>
      <Header memberName={member.name} onLogout={logout} />

      <div className={styles.container}>
        <SummaryCards
          totalInvestment={totalInvestment}
          totalCurrentValue={totalCurrentValue}
          totalProfit={totalProfit}
          realizedProfit={realizedProfit}
        />

        <HistoryChart history={history} days={historyDays} onChangeDays={setHistoryDays} />

        <div className={styles.twoCol}>
          <TopRanking topStocks={topStocks} />
          <AllocationChart chartData={chartData} />
        </div>

        <ProfitChart profitChartData={profitChartData} />

        <Toolbar
          keyword={keyword}
          setKeyword={setKeyword}
          onSearch={() => setAppliedKeyword(keyword)}
          onShowAll={() => {
            setKeyword("");
            setAppliedKeyword("");
            setSortByRate(false);
          }}
          sortByRate={sortByRate}
          onToggleSort={() => setSortByRate((v) => !v)}
          onRefreshPrices={refreshPrices}
          refreshing={refreshing}
          lastUpdated={lastUpdated}
        />

        <div id="stock-form">
          <StockForm
            key={editingStock ? `edit-${editingStock.id}` : `new-${formKey}`}
            tickers={tickers}
            heldTickers={heldTickers}
            editingStock={editingStock}
            onSaved={handleSaved}
            onCancel={resetForm}
          />
        </div>

        <StockTable
          stocks={visibleStocks}
          emptyMessage={
            stocks.length > 0 && appliedKeyword ? "검색 결과가 없습니다." : undefined
          }
          onEdit={editStock}
          onDelete={deleteStock}
          onSell={setSellingStock}
        />

        <TradeHistory trades={trades} />
      </div>

      {sellingStock && (
        <SellDialog
          stock={sellingStock}
          onClose={() => setSellingStock(null)}
          onSold={handleSold}
        />
      )}
    </div>
  );
}

export default App;
