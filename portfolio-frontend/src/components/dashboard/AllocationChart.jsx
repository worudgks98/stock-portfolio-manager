import { PieChart, Pie, Cell, Tooltip, Legend, ResponsiveContainer } from "recharts";
import styles from "./AllocationChart.module.css";

const COLORS = ["#3182f6", "#8b5cf6", "#14b8a6", "#f59e0b", "#ec4899", "#64748b"];

function AllocationChart({ chartData }) {
  return (
    <div className={styles.card}>
      <div className={styles.title}>포트폴리오 비중</div>

      {chartData.length === 0 ? (
        <div className={styles.empty}>보유 종목이 없습니다.</div>
      ) : (
        <ResponsiveContainer width="100%" height={300}>
          <PieChart>
            <Pie
              data={chartData}
              cx="50%"
              cy="50%"
              innerRadius={60}
              outerRadius={95}
              paddingAngle={2}
              dataKey="value"
              label={({ name, percent }) => `${name} ${(percent * 100).toFixed(0)}%`}
            >
              {chartData.map((entry, index) => (
                <Cell key={index} fill={COLORS[index % COLORS.length]} stroke="none" />
              ))}
            </Pie>

            <Tooltip formatter={(value) => `${value.toLocaleString()}원`} />
            <Legend />
          </PieChart>
        </ResponsiveContainer>
      )}
    </div>
  );
}

export default AllocationChart;
