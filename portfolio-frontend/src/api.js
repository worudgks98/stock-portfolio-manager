import axios from "axios";

// 세션 쿠키로 로그인 상태를 유지하므로 withCredentials가 필요하다.
const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL ?? "http://localhost:8080",
  withCredentials: true,
});

export function getErrorMessage(error, fallback = "요청에 실패했습니다.") {
  return error?.response?.data?.message ?? fallback;
}

export default api;
