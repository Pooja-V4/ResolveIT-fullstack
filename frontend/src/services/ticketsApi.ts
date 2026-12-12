import { api } from "./api";

export const ticketsApi = {
  list: (params?: Record<string, unknown>) => api.get<unknown>("/tickets", { params }),
  get: (id: number) => api.get<unknown>(`/tickets/${id}`),
  create: (payload: unknown) => api.post<unknown>("/tickets", payload),
  update: (id: number, payload: unknown) => api.put<unknown>(`/tickets/${id}`, payload),
  remove: (id: number) => api.delete<unknown>(`/tickets/${id}`),
  updateStatus: (id: number, payload: unknown) => api.patch<unknown>(`/tickets/${id}/status`, payload),
  assign: (id: number, payload: unknown) => api.patch<unknown>(`/tickets/${id}/assign`, payload),
  unassign: (id: number) => api.patch<unknown>(`/tickets/${id}/unassign`),
  history: (id: number) => api.get<unknown>(`/tickets/${id}/history`),
  assignmentHistory: (id: number) => api.get<unknown>(`/tickets/${id}/assignment-history`),
  agentTickets: (params?: Record<string, unknown>) => api.get<unknown>("/agents/tickets", { params }),
};
