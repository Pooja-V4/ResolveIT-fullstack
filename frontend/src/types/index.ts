export type Role = "EMPLOYEE" | "SUPPORT_AGENT" | "ADMIN";
export type TicketStatus = "OPEN" | "IN_PROGRESS" | "RESOLVED" | "CLOSED";
export type Priority = "LOW" | "MEDIUM" | "HIGH";
export type CategoryName = "HARDWARE" | "SOFTWARE" | "NETWORK" | "OTHER" | string;

export interface Employee {
  employee_id: number;
  name: string;
  email: string;
  role: Role;
  active: boolean;
  department: string;
  title: string;
}

export interface Category {
  category_id: number;
  name: CategoryName;
  description: string;
}

export interface Ticket {
  ticket_id: number;
  title: string;
  description: string;
  employee_id: number;
  assigned_to_employee_id: number | null;
  category_id: number;
  priority_id: number;
  status_id: number;
  created_at: string;
  updated_at: string;
}

export interface StatusHistory {
  history_id: number;
  ticket_id: number;
  previous_status_id: number | null;
  new_status_id: number;
  changed_by_employee_id: number;
  changed_at: string;
  remarks: string;
}

export interface AssignmentEvent {
  id: number;
  ticket_id: number;
  previous_agent_id: number | null;
  new_agent_id: number | null;
  changed_by_employee_id: number;
  changed_at: string;
}

export interface AppNotification {
  id: number;
  employee_id: number;
  title: string;
  message: string;
  read: boolean;
  created_at: string;
}

export interface DemoState {
  employees: Employee[];
  categories: Category[];
  tickets: Ticket[];
  history: StatusHistory[];
  assignments: AssignmentEvent[];
  notifications: AppNotification[];
}

export const STATUSES: { id: number; name: TicketStatus; label: string }[] = [
  { id: 1, name: "OPEN", label: "Open" },
  { id: 2, name: "IN_PROGRESS", label: "In progress" },
  { id: 3, name: "RESOLVED", label: "Resolved" },
  { id: 4, name: "CLOSED", label: "Closed" },
];

export const PRIORITIES: { id: number; name: Priority; label: string }[] = [
  { id: 1, name: "LOW", label: "Low" },
  { id: 2, name: "MEDIUM", label: "Medium" },
  { id: 3, name: "HIGH", label: "High" },
];
