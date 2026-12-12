import { api } from "./api";
import type {
  BackendAssignmentHistoryResponse,
  BackendPagedResponse,
  BackendStatusHistoryResponse,
  BackendTicketResponse,
} from "./mappers";

export interface TicketPayload {
  title: string;
  description: string;
  categoryId: number;
  priorityId: number;
}

export interface UpdateTicketStatusPayload {
  statusId: number;
  remarks?: string;
}

export interface AssignTicketPayload {
  agentId: number;
  remarks?: string;
}

export const ticketsApi = {
  list: (params?: Record<string, unknown>) =>
    api.get<BackendPagedResponse<BackendTicketResponse>>("/tickets", { params }),
  get: (id: number) => api.get<BackendTicketResponse>(`/tickets/${id}`),
  create: (payload: TicketPayload) => api.post<BackendTicketResponse>("/tickets", payload),
  update: (id: number, payload: TicketPayload) =>
    api.put<BackendTicketResponse>(`/tickets/${id}`, payload),
  remove: (id: number) => api.delete<void>(`/tickets/${id}`),
  updateStatus: (id: number, payload: UpdateTicketStatusPayload) =>
    api.patch<BackendTicketResponse>(`/tickets/${id}/status`, payload),
  assign: (id: number, payload: AssignTicketPayload) =>
    api.patch<BackendTicketResponse>(`/tickets/${id}/assign`, payload),
  unassign: (id: number, remarks?: string) =>
    api.patch<BackendTicketResponse>(`/tickets/${id}/unassign`, remarks ? { remarks } : undefined),
  history: (id: number) =>
    api.get<BackendStatusHistoryResponse[]>(`/tickets/${id}/history`),
  assignmentHistory: (id: number) =>
    api.get<BackendAssignmentHistoryResponse[]>(`/tickets/${id}/assignment-history`),
  agentTickets: (params?: Record<string, unknown>) =>
    api.get<BackendPagedResponse<BackendTicketResponse>>("/agents/tickets", { params }),
};
