import {
  BarChart,
  Bar,
  Cell,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  ResponsiveContainer,
} from "recharts";
import styles from "./ProfitChart.module.css";

function ProfitChart({ profitChartData }) {
  return (
    <div className={styles.card}>
      <div className={styles.title}>종목별 손익</div>

      {profitChartData.length === 0 ? (
        <div className={styles.empty}>보유 종목이 없습니다.</div>
      ) : (
        <ResponsiveContainer width="100%" height={300}>
          <BarChart data={profitChartData}>
            <CartesianGrid strokeDasharray="3 3" stroke="var(--border-color)" />
            <XAxis dataKey="name" tick={{ fontSize: 12 }} />
            <YAxis tick={{ fontSize: 12 }} />
            <Tooltip formatter={(value) => `${value.toLocaleString()}원`} />

            <Bar dataKey="profit" radius={[6, 6, 0, 0]}>
              {profitChartData.map((entry, index) => (
                <Cell key={index} fill={entry.profit >= 0 ? "#f04452" : "#3182f6"} />
              ))}
            </Bar>
          </BarChart>
        </ResponsiveContainer>
      )}
    </div>
  );
}

export default ProfitChart;
