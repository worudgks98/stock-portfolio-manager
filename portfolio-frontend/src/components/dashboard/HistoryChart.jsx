import { useState } from "react";
import {
  CartesianGrid,
  Legend,
  Line,
  LineChart,
  ReferenceLine,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";
import { percent, shortDate, won } from "../../format.js";
import styles from "./HistoryChart.module.css";

const PERIODS = [
  { days: 7, label: "1주" },
  { days: 30, label: "1개월" },
  { days: 90, label: "3개월" },
  { days: 0, label: "전체" },
];

const compactWon = (value) => {
  const abs = Math.abs(value);
  if (abs >= 100_000_000) return `${(value / 100_000_000).toFixed(1)}억`;
  if (abs >= 10_000) return `${Math.round(value / 10_000).toLocaleString()}만`;
  return value.toLocaleString();
};

function HistoryChart({ history, days, onChangeDays }) {
  const [metric, setMetric] = useState("amount");

  const data = history.map((h) => ({ ...h, label: shortDate(h.date) }));

  return (
    <div className={styles.card}>
      <div className={styles.header}>
        <div className={styles.title}>수익률 추이</div>
        <div className={styles.controls}>
          <div className={styles.segment}>
            <button
              className={metric === "amount" ? styles.active : ""}
              onClick={() => setMetric("amount")}
            >
              금액
            </button>
            <button
              className={metric === "rate" ? styles.active : ""}
              onClick={() => setMetric("rate")}
            >
              수익률
            </button>
          </div>
          <div className={styles.segment}>
            {PERIODS.map((p) => (
              <button
                key={p.days}
                className={days === p.days ? styles.active : ""}
                onClick={() => onChangeDays(p.days)}
              >
                {p.label}
              </button>
            ))}
          </div>
        </div>
      </div>

      {data.length === 0 ? (
        <div className={styles.empty}>
          아직 기록이 없습니다. 종목을 추가하면 매일 자동으로 기록됩니다.
        </div>
      ) : (
        <>
          {data.length === 1 && (
            <div className={styles.hint}>
              오늘부터 기록이 시작됐습니다. 날짜가 쌓이면 추이가 선으로 표시됩니다.
            </div>
          )}
          <ResponsiveContainer width="100%" height={280}>
            <LineChart data={data} margin={{ top: 8, right: 12, left: 0, bottom: 0 }}>
              <CartesianGrid strokeDasharray="3 3" stroke="var(--border-color)" vertical={false} />
              <XAxis dataKey="label" tick={{ fontSize: 12 }} tickLine={false} minTickGap={16} />
              {metric === "amount" ? (
                <>
                  <YAxis
                    tick={{ fontSize: 12 }}
                    tickFormatter={compactWon}
                    width={64}
                    domain={["auto", "auto"]}
                  />
                  <Tooltip
                    formatter={(value, name) => [won(value), name]}
                    labelFormatter={(_, payload) => payload?.[0]?.payload?.date ?? ""}
                  />
                  <Legend />
                  <Line
                    type="monotone"
                    dataKey="totalValue"
                    name="평가금액"
                    stroke="#3182f6"
                    strokeWidth={2}
                    dot={data.length <= 31}
                  />
                  <Line
                    type="monotone"
                    dataKey="totalInvestment"
                    name="투자금액"
                    stroke="#8b95a1"
                    strokeWidth={2}
                    strokeDasharray="5 4"
                    dot={false}
                  />
                </>
              ) : (
                <>
                  <YAxis
                    tick={{ fontSize: 12 }}
                    tickFormatter={(v) => `${v.toFixed(1)}%`}
                    width={56}
                    domain={["auto", "auto"]}
                  />
                  <Tooltip
                    formatter={(value) => [percent(value), "수익률"]}
                    labelFormatter={(_, payload) => payload?.[0]?.payload?.date ?? ""}
                  />
                  <ReferenceLine y={0} stroke="var(--border-color-strong)" />
                  <Line
                    type="monotone"
                    dataKey="profitRate"
                    name="수익률"
                    stroke="#f04452"
                    strokeWidth={2}
                    dot={data.length <= 31}
                  />
                </>
              )}
            </LineChart>
          </ResponsiveContainer>
        </>
      )}
    </div>
  );
}

export default HistoryChart;
