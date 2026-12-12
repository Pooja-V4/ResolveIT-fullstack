import axios, { type InternalAxiosRequestConfig } from "axios";
import { APP_MODE } from "../config";
import { extractErrorMessage, type BackendAuthResponse } from "./mappers";

export { APP_MODE };

export const ACCESS_TOKEN_KEY = "workdesk_api_token";
export const REFRESH_TOKEN_KEY = "workdesk_refresh_token";

const baseURL = import.meta.env.VITE_API_BASE_URL || "http://localhost:8081/api/v1";

export const api = axios.create({
  baseURL,
  timeout: 12000,
  headers: { "Content-Type": "application/json" },
});

export function setAuthTokens(accessToken: string, refreshToken?: string) {
  localStorage.setItem(ACCESS_TOKEN_KEY, accessToken);
  if (refreshToken) {
    localStorage.setItem(REFRESH_TOKEN_KEY, refreshToken);
  }
}

export function clearAuthTokens() {
  localStorage.removeItem(ACCESS_TOKEN_KEY);
  localStorage.removeItem(REFRESH_TOKEN_KEY);
}

api.interceptors.request.use((config) => {
  const token = localStorage.getItem(ACCESS_TOKEN_KEY);
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

type RetryableConfig = InternalAxiosRequestConfig & { _retry?: boolean };

let refreshPromise: Promise<string | null> | null = null;

async function refreshAccessToken(): Promise<string | null> {
  const refreshToken = localStorage.getItem(REFRESH_TOKEN_KEY);
  if (!refreshToken) return null;

  if (!refreshPromise) {
    refreshPromise = axios
      .post<BackendAuthResponse>(`${baseURL}/auth/refresh`, { refreshToken })
      .then((res) => {
        setAuthTokens(res.data.accessToken, res.data.refreshToken);
        return res.data.accessToken;
      })
      .catch(() => {
        clearAuthTokens();
        return null;
      })
      .finally(() => {
        refreshPromise = null;
      });
  }

  return refreshPromise;
}

api.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error.config as RetryableConfig | undefined;
    const status = error.response?.status;
    const requestUrl = originalRequest?.url || "";
    const isAuthEndpoint =
      requestUrl.includes("/auth/login") || requestUrl.includes("/auth/refresh");

    if (status === 401 && originalRequest && !originalRequest._retry && !isAuthEndpoint) {
      originalRequest._retry = true;
      const newToken = await refreshAccessToken();
      if (newToken) {
        originalRequest.headers.Authorization = `Bearer ${newToken}`;
        return api(originalRequest);
      }
    }

    return Promise.reject(new Error(extractErrorMessage(error, "Unable to complete request.")));
  },
);

export const endpoints = {
  login: "/auth/login",
  refresh: "/auth/refresh",
  logout: "/auth/logout",
  me: "/auth/me",
  tickets: "/tickets",
  employees: "/employees",
  categories: "/categories",
  priorities: "/priorities",
  statuses: "/ticket-statuses",
};
