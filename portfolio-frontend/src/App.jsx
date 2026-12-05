import { useEffect, useState } from "react";
import axios from "axios";

import Header from "./components/layout/Header.jsx";
import AuthScreen from "./components/auth/AuthScreen.jsx";
import SummaryCards from "./components/dashboard/SummaryCards.jsx";
import TopRanking from "./components/dashboard/TopRanking.jsx";
import AllocationChart from "./components/dashboard/AllocationChart.jsx";
import ProfitChart from "./components/dashboard/ProfitChart.jsx";
import Toolbar from "./components/stocks/Toolbar.jsx";
import StockForm from "./components/stocks/StockForm.jsx";
import StockTable from "./components/stocks/StockTable.jsx";

import styles from "./App.module.css";

function App() {

  const [stocks, setStocks] = useState([]);

  const [stockName, setStockName] = useState("");
  const [ticker, setTicker] = useState("");
  const [buyPrice, setBuyPrice] = useState("");
  const [currentPrice, setCurrentPrice] = useState("");
  const [quantity, setQuantity] = useState("");
  const [editingId, setEditingId] = useState(null);
  const [keyword, setKeyword] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [name, setName] = useState("");
  const [loginEmail, setLoginEmail] = useState("");
  const [loginPassword, setLoginPassword] = useState("");
  const [memberName, setMemberName] = useState("");
  const memberId = localStorage.getItem("memberId");

  const loadStocks = () => {

    const memberId =
      localStorage.getItem("memberId");

    axios
      .get(
        `http://localhost:8080/api/stocks/member/${memberId}`
      )
      .then((response) => {
        setStocks(response.data);
      });
  };

  useEffect(() => {

    const name =
      localStorage.getItem("memberName");

    if(name){
      setMemberName(name);
    }

  }, []);

  useEffect(() => {

    if (!ticker) {
      return;
    }

    loadCurrentPrice();

  }, [ticker]);

  useEffect(() => {
    loadStocks();
  }, []);

  const deleteStock = (id) => {
        axios
          .delete(`http://localhost:8080/api/stocks/${id}`)
          .then(() => {
            loadStocks();
          });
      };

  const editStock = (stock) => {

    setEditingId(stock.id);

    setStockName(stock.stockName);
    setTicker(stock.ticker);
    setBuyPrice(stock.buyPrice);
    setCurrentPrice(stock.currentPrice);
    setQuantity(stock.quantity);
  };

  const updateStock = () => {

    const request = {
      stockName,
      ticker: ticker,
      buyPrice: Number(buyPrice),
      currentPrice: Number(currentPrice),
      quantity: Number(quantity)
    };

    axios
      .put(
        `http://localhost:8080/api/stocks/${editingId}`,
        request
      )
      .then(() => {

        setEditingId(null);

        setStockName("");
        setTicker("");
        setBuyPrice("");
        setCurrentPrice("");
        setQuantity("");

        loadStocks();
      });
  };

  const searchStock = () => {

    const memberId =
      localStorage.getItem("memberId");

    axios
      .get(
        `http://localhost:8080/api/stocks/search?memberId=${memberId}&keyword=${keyword}`
      )
      .then((response) => {
        setStocks(response.data);
      });
  };

  const sortByProfitRate = () => {

    const memberId =
      localStorage.getItem("memberId");

    axios
      .get(
        `http://localhost:8080/api/stocks/sort/profit-rate/${memberId}`
      )
      .then((response) => {
        setStocks(response.data);
      });
  };

  const loadCurrentPrice = () => {

    axios
      .get(
        `http://localhost:8080/api/stocks/price/${ticker}`
      )
      .then((response) => {

        setCurrentPrice(
          Math.round(response.data)
        );

      });
  };

  const loadTicker = () => {

    axios
      .get(
        `http://localhost:8080/api/stocks/ticker?stockName=${stockName}`
      )
      .then((response) => {

        setTicker(response.data);

        return axios.get(
          `http://localhost:8080/api/stocks/price/${response.data}`
        );

      })
      .then((response) => {

        setCurrentPrice(
          response.data
        );

      })
      .catch(() => {

        alert("등록되지 않은 종목입니다.");

      });
  };

  const addStock = () => {

      const request = {
        stockName: stockName,
        ticker: ticker,
        buyPrice: Number(buyPrice),
        currentPrice: Number(currentPrice),
        quantity: Number(quantity)
      };

      const memberId =
        localStorage.getItem("memberId");

      axios.post(
        `http://localhost:8080/api/stocks/${memberId}`,
        request
      )
      .then(() => {

        setStockName("");
        setTicker("");
        setBuyPrice("");
        setCurrentPrice("");
        setQuantity("");

        loadStocks();
      });
    };

  const signup = () => {

    axios.post(
      "http://localhost:8080/api/members",
      {
        email,
        password,
        name
      }
    )
    .then(() => {

      alert("회원가입 성공");

      setEmail("");
      setPassword("");
      setName("");
    });
  };

  const login = () => {

    axios.post(
      "http://localhost:8080/api/members/login",
      {
        email: loginEmail,
        password: loginPassword
      }
    )
    .then((response) => {

        console.log(response.data);

      localStorage.setItem(
        "memberId",
        response.data.id
      );

      localStorage.setItem(
        "memberName",
        response.data.name
      );

      setMemberName(
        response.data.name
      );

      alert("로그인 성공");

      window.location.reload();
    });
  };
  const logout = () => {

    localStorage.removeItem("memberId");
    localStorage.removeItem("memberName");

    alert("로그아웃 되었습니다.");

    window.location.reload();
  };

  const refreshPrices = () => {

    axios
      .post(
        "http://localhost:8080/api/stocks/refresh"
      )
      .then(() => {

        alert("가격 갱신 완료");

        loadStocks();

      });
  };

  const totalInvestment = stocks.reduce(
    (sum, stock) => sum + stock.investment,
    0
  );

  const totalCurrentValue = stocks.reduce(
    (sum, stock) => sum + stock.currentValue,
    0
  );

  const totalProfit = stocks.reduce(
    (sum, stock) => sum + stock.profit,
    0
  );

  const topStocks = [...stocks]
    .sort(
      (a, b) =>
        b.profitRate - a.profitRate
    )
    .slice(0, 3);

  const chartData = stocks.map((stock) => ({
    name: stock.stockName,
    value: stock.currentValue
  }));

  const profitChartData = stocks.map((stock) => ({
    name: stock.stockName,
    profit: stock.profit
  }));

  if (!memberId) {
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
      <Header memberName={memberName} onLogout={logout} />

      <div className={styles.container}>
        <SummaryCards
          totalInvestment={totalInvestment}
          totalCurrentValue={totalCurrentValue}
          totalProfit={totalProfit}
        />

        <div className={styles.twoCol}>
          <TopRanking topStocks={topStocks} />
          <AllocationChart chartData={chartData} />
        </div>

        <ProfitChart profitChartData={profitChartData} />

        <Toolbar
          keyword={keyword}
          setKeyword={setKeyword}
          onSearch={searchStock}
          onShowAll={loadStocks}
          onSortByProfitRate={sortByProfitRate}
          onRefreshPrices={refreshPrices}
        />

        <StockForm
          stockName={stockName}
          setStockName={setStockName}
          buyPrice={buyPrice}
          setBuyPrice={setBuyPrice}
          currentPrice={currentPrice}
          quantity={quantity}
          setQuantity={setQuantity}
          editingId={editingId}
          onLoadTicker={loadTicker}
          onAdd={addStock}
          onUpdate={updateStock}
        />

        <StockTable
          stocks={stocks}
          memberId={memberId}
          onEdit={editStock}
          onDelete={deleteStock}
        />
      </div>
    </div>
  );
}

export default App;
