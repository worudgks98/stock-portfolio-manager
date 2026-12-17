// 숫자/날짜 표시 형식 모음

export function won(value) {
  if (value === null || value === undefined || Number.isNaN(value)) return "-";
  return `${Math.round(value).toLocaleString()}원`;
}

export function number(value) {
  if (value === null || value === undefined || Number.isNaN(value)) return "-";
  return Math.round(value).toLocaleString();
}

// 보유·거래 수량 (소수점 주식은 6자리까지)
export function shares(value) {
  if (value === null || value === undefined || Number.isNaN(value)) return "-";
  return value.toLocaleString(undefined, { maximumFractionDigits: 6 });
}

export function isValidShares(text) {
  return /^(\d+\.?\d{0,6}|\.\d{1,6})$/.test(text) && Number(text) > 0;
}

// 수수료·세금 입력값. 비우면 0원
export function isValidFee(text) {
  return /^\d*$/.test(text);
}

// <input type="date">용 오늘 날짜 (yyyy-mm-dd)
export function today() {
  const now = new Date();
  const pad = (n) => String(n).padStart(2, "0");
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`;
}

export function signedWon(value) {
  if (value === null || value === undefined) return "-";
  return `${value > 0 ? "+" : ""}${Math.round(value).toLocaleString()}원`;
}

export function dollar(value) {
  if (value === null || value === undefined || Number.isNaN(value)) return "-";
  return `$${value.toLocaleString(undefined, {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })}`;
}

export function fxRate(value) {
  if (value === null || value === undefined) return "-";
  return value.toLocaleString(undefined, {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  });
}

export function percent(value) {
  if (value === null || value === undefined || Number.isNaN(value)) return "-";
  return `${value > 0 ? "+" : ""}${value.toFixed(2)}%`;
}

export function dateTime(iso) {
  if (!iso) return "-";
  // 지난 거래일로 입력한 기록은 시각을 모르므로 날짜만 표시
  if (/T00:00(:00)?$/.test(iso)) {
    return new Date(iso).toLocaleDateString("ko-KR", {
      year: "2-digit",
      month: "2-digit",
      day: "2-digit",
    });
  }
  return new Date(iso).toLocaleString("ko-KR", {
    year: "2-digit",
    month: "2-digit",
    day: "2-digit",
    hour: "2-digit",
    minute: "2-digit",
  });
}

export function clock(iso) {
  if (!iso) return "-";
  return new Date(iso).toLocaleTimeString("ko-KR", {
    hour: "2-digit",
    minute: "2-digit",
  });
}

export function shortDate(isoDate) {
  if (!isoDate) return "";
  const [, month, day] = isoDate.split("-");
  return `${Number(month)}/${Number(day)}`;
}

export function riseFallClass(value, styles) {
  if (value > 0) return styles.rise;
  if (value < 0) return styles.fall;
  return "";
}
