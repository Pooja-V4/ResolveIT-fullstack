import { api } from "./api";

export const referenceApi = {
  categories: () => api.get<unknown>("/categories"),
  createCategory: (payload: unknown) => api.post<unknown>("/categories", payload),
  updateCategory: (id: number, payload: unknown) => api.put<unknown>(`/categories/${id}`, payload),
  deleteCategory: (id: number) => api.delete<unknown>(`/categories/${id}`),
  priorities: () => api.get<unknown>("/priorities"),
  statuses: () => api.get<unknown>("/ticket-statuses"),
  dashboardSummary: () => api.get<unknown>("/dashboard/summary"),
  statusCounts: () => api.get<unknown>("/dashboard/status-counts"),
  priorityCounts: () => api.get<unknown>("/dashboard/priority-counts"),
  categoryCounts: () => api.get<unknown>("/dashboard/category-counts"),
};
