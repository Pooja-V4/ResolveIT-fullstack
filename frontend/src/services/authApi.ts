import { api } from "./api";

export const authApi = {
  // TODO(api-contract): Define LoginRequest/LoginResponse after token and user DTOs are confirmed.
  login: (payload: unknown) => api.post<unknown>("/auth/login", payload),
  refresh: (payload: unknown) => api.post<unknown>("/auth/refresh", payload),
  logout: () => api.post<unknown>("/auth/logout"),
  me: () => api.get<unknown>("/auth/me"),
};
