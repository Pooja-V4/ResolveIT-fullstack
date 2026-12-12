import { api } from "./api";
import type { BackendAuthResponse, BackendEmployeeResponse } from "./mappers";

export interface LoginPayload {
  email: string;
  password: string;
}

export interface RefreshPayload {
  refreshToken: string;
}

export const authApi = {
  login: (payload: LoginPayload) => api.post<BackendAuthResponse>("/auth/login", payload),
  refresh: (payload: RefreshPayload) => api.post<BackendAuthResponse>("/auth/refresh", payload),
  logout: (payload?: RefreshPayload) => api.post<void>("/auth/logout", payload),
  me: () => api.get<BackendEmployeeResponse>("/auth/me"),
};
