import axios from "axios";
export const API_URL = process.env.NEXT_PUBLIC_API_URL || "http://localhost:8080";
export const api = axios.create({ baseURL: API_URL, withCredentials: true });
// Fetch a session-bound token for every mutation, including login and logout.
api.interceptors.request.use(async config => {
  if (!["get", "head", "options"].includes((config.method || "get").toLowerCase())) {
    const { data } = await axios.get<{ headerName: string; token: string }>(`${API_URL}/api/v1/auth/csrf`, { withCredentials: true, timeout: 10000 });
    config.headers.set(data.headerName, data.token);
  }
  return config;
});
export function errorMessage(error: unknown, fallback: string): string {
  return axios.isAxiosError(error) && typeof error.response?.data?.message === "string"
    ? error.response.data.message : fallback;
}
