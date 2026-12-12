import axios from "axios";
import { APP_MODE } from "../config";

export { APP_MODE };

export const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || "http://localhost:8080/api/v1",
  timeout: 12000,
  headers: { "Content-Type": "application/json" },
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem("workdesk_api_token");
  // TODO(api-contract): Confirm authorization scheme and refresh-token storage.
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    // TODO(api-contract): Normalize once backend error response shape is confirmed.
    return Promise.reject(error);
  },
);

// API mode remains explicit. Payload DTOs and pagination parameters are intentionally
// not guessed; wire these methods after the backend contracts are confirmed.
export const endpoints = {
  login: "/auth/login",
  me: "/auth/me",
  tickets: "/tickets",
  employees: "/employees",
  categories: "/categories",
  priorities: "/priorities",
  statuses: "/ticket-statuses",
};
