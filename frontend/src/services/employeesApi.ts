import { api } from "./api";
import type { Role } from "../types";
import type { BackendEmployeeResponse } from "./mappers";

export interface CreateEmployeePayload {
  name: string;
  email: string;
  role: Role;
  active?: boolean;
  password?: string;
}

export interface UpdateEmployeePayload {
  name: string;
  email: string;
  role: Role;
  active: boolean;
}

export const employeesApi = {
  list: (params?: Record<string, unknown>) =>
    api.get<BackendEmployeeResponse[]>("/employees", { params }),
  get: (id: number) => api.get<BackendEmployeeResponse>(`/employees/${id}`),
  create: (payload: CreateEmployeePayload) =>
    api.post<BackendEmployeeResponse>("/employees", payload),
  update: (id: number, payload: UpdateEmployeePayload) =>
    api.put<BackendEmployeeResponse>(`/employees/${id}`, payload),
  updateRole: (id: number, role: Role) =>
    api.patch<BackendEmployeeResponse>(`/employees/${id}/role`, { role }),
  updateStatus: (id: number, active: boolean) =>
    api.patch<BackendEmployeeResponse>(`/employees/${id}/status`, { active }),
  remove: (id: number) => api.delete<void>(`/employees/${id}`),
};
