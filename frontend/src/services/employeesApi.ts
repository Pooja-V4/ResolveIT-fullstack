import { api } from "./api";

export const employeesApi = {
  list: (params?: Record<string, unknown>) => api.get<unknown>("/employees", { params }),
  get: (id: number) => api.get<unknown>(`/employees/${id}`),
  create: (payload: unknown) => api.post<unknown>("/employees", payload),
  update: (id: number, payload: unknown) => api.put<unknown>(`/employees/${id}`, payload),
  updateRole: (id: number, payload: unknown) => api.patch<unknown>(`/employees/${id}/role`, payload),
  updateStatus: (id: number, payload: unknown) => api.patch<unknown>(`/employees/${id}/status`, payload),
  remove: (id: number) => api.delete<unknown>(`/employees/${id}`),
};
