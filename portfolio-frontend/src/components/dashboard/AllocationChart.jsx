import { PieChart, Pie, Cell, Tooltip, ResponsiveContainer } from "recharts";
import styles from "./AllocationChart.module.css";

const COLORS = ["#3182f6", "#8b5cf6", "#14b8a6", "#f59e0b", "#ec4899", "#64748b"];

// 글자 폭 어림값(px): 한글은 넓고 영문·숫자는 좁다
const textWidth = (text) =>
  [...text].reduce((sum, ch) => sum + (ch.charCodeAt(0) > 0x2e80 ? 15 : 9), 0);

// 차트 밖으로 잘리지 않게 남은 폭만큼만 종목명을 표시한다 (전체 이름은 범례에 있다)
function sliceLabel({ name, percent, x, cx, textAnchor }) {
  const rate = `${(percent * 100).toFixed(0)}%`;
  const available = textAnchor === "end" ? x : cx * 2 - x;
  const full = `${name} ${rate}`;
  if (textWidth(full) <= available) return full;

  let short = name;
  while (short && textWidth(`${short}… ${rate}`) > available) short = short.slice(0, -1);
  return short.length >= 2 ? `${short.trimEnd()}… ${rate}` : rate;
}

function AllocationChart({ chartData }) {
  return (
    <div className={styles.card}>
      <div className={styles.title}>포트폴리오 비중</div>

      {chartData.length === 0 ? (
        <div className={styles.empty}>보유 종목이 없습니다.</div>
      ) : (
        <>
          <ResponsiveContainer width="100%" height={290}>
            <PieChart>
              <Pie
                data={chartData}
                cx="50%"
                cy="50%"
                innerRadius="40%"
                outerRadius="62%"
                paddingAngle={2}
                dataKey="value"
                label={sliceLabel}
              >
                {chartData.map((entry, index) => (
                  <Cell key={index} fill={COLORS[index % COLORS.length]} stroke="none" />
                ))}
              </Pie>

              <Tooltip formatter={(value) => `${value.toLocaleString()}원`} />
            </PieChart>
          </ResponsiveContainer>

          <ul className={styles.legend}>
            {chartData.map((entry, index) => (
              <li key={index}>
                <span style={{ background: COLORS[index % COLORS.length] }} />
                {entry.name}
              </li>
            ))}
          </ul>
        </>
      )}
    </div>
  );
}

export default AllocationChart;
