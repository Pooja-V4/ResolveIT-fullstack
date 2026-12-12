import { createContext, useContext, useMemo, useState, type ReactNode } from "react";
import { initialDemoState } from "../data/demo";
import type { Category, DemoState, Employee, Role, Ticket } from "../types";

const STORAGE_KEY = "workdesk_demo_state_v1";
type TicketInput = Pick<Ticket, "title" | "description" | "category_id" | "priority_id">;
interface DataContextValue extends DemoState {
  createTicket: (input: TicketInput, employeeId: number) => Ticket;
  updateTicket: (id: number, input: Partial<TicketInput>) => void;
  deleteTicket: (id: number) => void;
  assignTicket: (id: number, agentId: number | null, actorId: number) => void;
  changeStatus: (id: number, statusId: number, remarks: string, actorId: number) => void;
  saveEmployee: (employee: Partial<Employee> & Pick<Employee, "name" | "email" | "role">) => void;
  deleteEmployee: (id: number) => void;
  toggleEmployee: (id: number) => void;
  saveCategory: (category: Partial<Category> & Pick<Category, "name" | "description">) => void;
  deleteCategory: (id: number) => void;
  markRead: (id: number) => void;
  markAllRead: (employeeId: number) => void;
  resetDemo: () => void;
}
const DataContext = createContext<DataContextValue | null>(null);

function loadState(): DemoState {
  try {
    const saved = localStorage.getItem(STORAGE_KEY);
    return saved ? JSON.parse(saved) as DemoState : initialDemoState;
  } catch {
    return initialDemoState;
  }
}

export function DataProvider({ children }: { children: ReactNode }) {
  const [state, setState] = useState<DemoState>(loadState);
  const commit = (updater: (current: DemoState) => DemoState) => {
    setState((current) => {
      const next = updater(current);
      localStorage.setItem(STORAGE_KEY, JSON.stringify(next));
      return next;
    });
  };
  const nextId = <T,>(items: T[], key: keyof T) =>
    Math.max(0, ...items.map((item) => Number(item[key]))) + 1;
  const notify = (current: DemoState, employeeId: number, title: string, message: string) => ({
    ...current,
    notifications: [{ id: nextId(current.notifications, "id"), employee_id: employeeId, title, message, read: false, created_at: new Date().toISOString() }, ...current.notifications],
  });

  const value: DataContextValue = {
    ...state,
    createTicket: (input, employeeId) => {
      const ticket: Ticket = { ...input, ticket_id: Math.max(1048, ...state.tickets.map((t) => t.ticket_id)) + 1, employee_id: employeeId, assigned_to_employee_id: null, status_id: 1, created_at: new Date().toISOString(), updated_at: new Date().toISOString() };
      commit((current) => ({ ...current, tickets: [ticket, ...current.tickets], history: [{ history_id: nextId(current.history, "history_id"), ticket_id: ticket.ticket_id, previous_status_id: null, new_status_id: 1, changed_by_employee_id: employeeId, changed_at: ticket.created_at, remarks: "Ticket created" }, ...current.history] }));
      return ticket;
    },
    updateTicket: (id, input) => commit((current) => ({ ...current, tickets: current.tickets.map((t) => t.ticket_id === id ? { ...t, ...input, updated_at: new Date().toISOString() } : t) })),
    deleteTicket: (id) => commit((current) => ({ ...current, tickets: current.tickets.filter((t) => t.ticket_id !== id), history: current.history.filter((h) => h.ticket_id !== id), assignments: current.assignments.filter((a) => a.ticket_id !== id) })),
    assignTicket: (id, agentId, actorId) => commit((current) => {
      const ticket = current.tickets.find((t) => t.ticket_id === id);
      if (!ticket) return current;
      let next: DemoState = { ...current, tickets: current.tickets.map((t) => t.ticket_id === id ? { ...t, assigned_to_employee_id: agentId, updated_at: new Date().toISOString() } : t), assignments: [{ id: nextId(current.assignments, "id"), ticket_id: id, previous_agent_id: ticket.assigned_to_employee_id, new_agent_id: agentId, changed_by_employee_id: actorId, changed_at: new Date().toISOString() }, ...current.assignments] };
      if (agentId) next = notify(next, agentId, "Ticket assigned", `Ticket #${id} has been assigned to you.`);
      return next;
    }),
    changeStatus: (id, statusId, remarks, actorId) => commit((current) => {
      const ticket = current.tickets.find((t) => t.ticket_id === id);
      if (!ticket || ticket.status_id === statusId) return current;
      let next: DemoState = { ...current, tickets: current.tickets.map((t) => t.ticket_id === id ? { ...t, status_id: statusId, updated_at: new Date().toISOString() } : t), history: [{ history_id: nextId(current.history, "history_id"), ticket_id: id, previous_status_id: ticket.status_id, new_status_id: statusId, changed_by_employee_id: actorId, changed_at: new Date().toISOString(), remarks }, ...current.history] };
      next = notify(next, ticket.employee_id, "Ticket status updated", `Ticket #${id} has a new status.`);
      return next;
    }),
    saveEmployee: (employee) => commit((current) => {
      const id = employee.employee_id || nextId(current.employees, "employee_id");
      const record: Employee = { employee_id: id, name: employee.name, email: employee.email, role: employee.role as Role, active: employee.active ?? true, department: employee.department || "General", title: employee.title || "Team member" };
      return { ...current, employees: employee.employee_id ? current.employees.map((e) => e.employee_id === id ? record : e) : [...current.employees, record] };
    }),
    deleteEmployee: (id) => commit((current) => ({ ...current, employees: current.employees.filter((e) => e.employee_id !== id), tickets: current.tickets.map((t) => t.assigned_to_employee_id === id ? { ...t, assigned_to_employee_id: null } : t) })),
    toggleEmployee: (id) => commit((current) => ({ ...current, employees: current.employees.map((e) => e.employee_id === id ? { ...e, active: !e.active } : e) })),
    saveCategory: (category) => commit((current) => {
      const id = category.category_id || nextId(current.categories, "category_id");
      const record = { category_id: id, name: category.name.toUpperCase(), description: category.description };
      return { ...current, categories: category.category_id ? current.categories.map((c) => c.category_id === id ? record : c) : [...current.categories, record] };
    }),
    deleteCategory: (id) => commit((current) => ({ ...current, categories: current.categories.filter((c) => c.category_id !== id) })),
    markRead: (id) => commit((current) => ({ ...current, notifications: current.notifications.map((n) => n.id === id ? { ...n, read: true } : n) })),
    markAllRead: (employeeId) => commit((current) => ({ ...current, notifications: current.notifications.map((n) => n.employee_id === employeeId ? { ...n, read: true } : n) })),
    resetDemo: () => { localStorage.removeItem(STORAGE_KEY); setState(initialDemoState); },
  };
  return <DataContext.Provider value={useMemo(() => value, [state])}>{children}</DataContext.Provider>;
}

export function useData() {
  const value = useContext(DataContext);
  if (!value) throw new Error("useData must be used within DataProvider");
  return value;
}
