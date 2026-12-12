import type {
  AssignmentEvent,
  Category,
  Employee,
  Role,
  StatusHistory,
  Ticket,
} from "../types";

export interface BackendEmployeeSummary {
  employeeId: number;
  name: string;
  email: string;
  role: Role;
}

export interface BackendEmployeeResponse extends BackendEmployeeSummary {
  active: boolean;
}

export interface BackendCategoryResponse {
  categoryId: number;
  categoryName: string;
}

export interface BackendPriorityResponse {
  priorityId: number;
  priorityName: string;
}

export interface BackendTicketStatusResponse {
  statusId: number;
  statusName: string;
}

export interface BackendTicketResponse {
  ticketId: number;
  title: string;
  description: string;
  createdBy: BackendEmployeeSummary;
  assignedTo: BackendEmployeeSummary | null;
  category: BackendCategoryResponse;
  priority: BackendPriorityResponse;
  status: BackendTicketStatusResponse;
  createdAt: string;
  updatedAt: string;
}

export interface BackendPagedResponse<T> {
  content: T[];
  currentPage: number;
  pageSize: number;
  totalElements: number;
  totalPages: number;
  lastPage: boolean;
}

export interface BackendStatusHistoryResponse {
  historyId: number;
  ticketId: number;
  previousStatus: BackendTicketStatusResponse | null;
  newStatus: BackendTicketStatusResponse;
  changedBy: BackendEmployeeSummary;
  changedAt: string;
  remarks: string | null;
}

export interface BackendAssignmentHistoryResponse {
  assignmentHistoryId: number;
  ticketId: number;
  previousAgent: BackendEmployeeSummary | null;
  newAgent: BackendEmployeeSummary | null;
  changedBy: BackendEmployeeSummary;
  changedAt: string;
  remarks: string | null;
}

export interface BackendAuthResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresInMs: number;
  employee: BackendEmployeeResponse;
}

export interface BackendErrorResponse {
  timestamp?: string;
  status?: number;
  error?: string;
  message?: string;
  path?: string;
  validationDetails?: Record<string, string>;
}

const ROLE_TITLES: Record<Role, string> = {
  EMPLOYEE: "Employee",
  SUPPORT_AGENT: "Support agent",
  ADMIN: "Administrator",
};

const CATEGORY_DESCRIPTIONS: Record<string, string> = {
  HARDWARE: "Laptops, monitors, peripherals, and physical workplace devices.",
  SOFTWARE: "Applications, licenses, operating system issues, and installations.",
  NETWORK: "Wi-Fi, VPN access, internal DNS, and office connectivity.",
  OTHER: "General workplace IT requests that fall outside standard categories.",
};

export function mapEmployee(emp: BackendEmployeeResponse): Employee {
  return {
    employee_id: emp.employeeId,
    name: emp.name,
    email: emp.email,
    role: emp.role,
    active: emp.active,
    department: "WorkDesk",
    title: ROLE_TITLES[emp.role] || "Team member",
  };
}

export function mapEmployeeSummary(emp: BackendEmployeeSummary): Employee {
  return {
    employee_id: emp.employeeId,
    name: emp.name,
    email: emp.email,
    role: emp.role,
    active: true,
    department: "WorkDesk",
    title: ROLE_TITLES[emp.role] || "Team member",
  };
}

export function mapCategory(cat: BackendCategoryResponse): Category {
  return {
    category_id: cat.categoryId,
    name: cat.categoryName,
    description:
      CATEGORY_DESCRIPTIONS[cat.categoryName.toUpperCase()] ||
      `${cat.categoryName} support requests`,
  };
}

export function mapTicket(ticket: BackendTicketResponse): Ticket {
  return {
    ticket_id: ticket.ticketId,
    title: ticket.title,
    description: ticket.description,
    employee_id: ticket.createdBy.employeeId,
    assigned_to_employee_id: ticket.assignedTo ? ticket.assignedTo.employeeId : null,
    category_id: ticket.category.categoryId,
    priority_id: ticket.priority.priorityId,
    status_id: ticket.status.statusId,
    created_at: ticket.createdAt,
    updated_at: ticket.updatedAt,
  };
}

export function mapStatusHistory(item: BackendStatusHistoryResponse): StatusHistory {
  return {
    history_id: item.historyId,
    ticket_id: item.ticketId,
    previous_status_id: item.previousStatus ? item.previousStatus.statusId : null,
    new_status_id: item.newStatus.statusId,
    changed_by_employee_id: item.changedBy.employeeId,
    changed_at: item.changedAt,
    remarks: item.remarks || "",
  };
}

export function mapAssignmentHistory(item: BackendAssignmentHistoryResponse): AssignmentEvent {
  return {
    id: item.assignmentHistoryId,
    ticket_id: item.ticketId,
    previous_agent_id: item.previousAgent ? item.previousAgent.employeeId : null,
    new_agent_id: item.newAgent ? item.newAgent.employeeId : null,
    changed_by_employee_id: item.changedBy.employeeId,
    changed_at: item.changedAt,
  };
}

export function collectSummariesFromTickets(tickets: BackendTicketResponse[]): Employee[] {
  const byId = new Map<number, Employee>();
  for (const ticket of tickets) {
    byId.set(ticket.createdBy.employeeId, mapEmployeeSummary(ticket.createdBy));
    if (ticket.assignedTo) {
      byId.set(ticket.assignedTo.employeeId, mapEmployeeSummary(ticket.assignedTo));
    }
  }
  return Array.from(byId.values());
}

export function extractErrorMessage(err: unknown, fallback = "Request failed."): string {
  if (err && typeof err === "object") {
    const maybeAxios = err as {
      response?: { data?: BackendErrorResponse };
      message?: string;
    };
    const data = maybeAxios.response?.data;
    if (data?.validationDetails && Object.keys(data.validationDetails).length > 0) {
      const firstDetail = Object.values(data.validationDetails)[0];
      if (firstDetail) return firstDetail;
    }
    if (data?.message) return data.message;
    if (maybeAxios.message) return maybeAxios.message;
  }
  return fallback;
}
