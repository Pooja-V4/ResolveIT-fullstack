import { api } from "./api";
import type {
  BackendCategoryResponse,
  BackendPriorityResponse,
  BackendTicketStatusResponse,
} from "./mappers";

export interface CategoryPayload {
  categoryName: string;
}

export interface BackendDashboardSummary {
  totalTickets: number;
  openTickets: number;
  inProgressTickets: number;
  resolvedTickets: number;
  closedTickets: number;
  highPriorityTickets: number;
  assignedToMeTickets: number;
}

export interface BackendCountMetric {
  label: string;
  count: number;
}

export const referenceApi = {
  categories: () => api.get<BackendCategoryResponse[]>("/categories"),
  createCategory: (payload: CategoryPayload) =>
    api.post<BackendCategoryResponse>("/categories", payload),
  updateCategory: (id: number, payload: CategoryPayload) =>
    api.put<BackendCategoryResponse>(`/categories/${id}`, payload),
  deleteCategory: (id: number) => api.delete<void>(`/categories/${id}`),
  priorities: () => api.get<BackendPriorityResponse[]>("/priorities"),
  statuses: () => api.get<BackendTicketStatusResponse[]>("/ticket-statuses"),
  dashboardSummary: () => api.get<BackendDashboardSummary>("/dashboard/summary"),
  statusCounts: () => api.get<BackendCountMetric[]>("/dashboard/status-counts"),
  priorityCounts: () => api.get<BackendCountMetric[]>("/dashboard/priority-counts"),
  categoryCounts: () => api.get<BackendCountMetric[]>("/dashboard/category-counts"),
};
