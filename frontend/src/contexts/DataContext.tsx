import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from "react";
import { APP_MODE } from "../config";
import { initialDemoState } from "../data/demo";
import { employeesApi } from "../services/employeesApi";
import {
  collectSummariesFromTickets,
  mapAssignmentHistory,
  mapCategory,
  mapEmployee,
  mapEmployeeSummary,
  mapStatusHistory,
  mapTicket,
} from "../services/mappers";
import { referenceApi } from "../services/referenceApi";
import { ticketsApi } from "../services/ticketsApi";
import {
  PRIORITIES,
  STATUSES,
  type Category,
  type DemoState,
  type Employee,
  type Priority,
  type Role,
  type Ticket,
  type TicketStatus,
} from "../types";
import { useAuth } from "./AuthContext";

const STORAGE_KEY = "workdesk_demo_state_v1";
type TicketInput = Pick<Ticket, "title" | "description" | "category_id" | "priority_id">;
type EmployeeInput = Partial<Employee> & Pick<Employee, "name" | "email" | "role"> & { password?: string };

export interface LookupPriorityOption {
  id: number;
  name: Priority;
  label: string;
}

export interface LookupStatusOption {
  id: number;
  name: TicketStatus;
  label: string;
}

interface DataContextValue extends DemoState {
  priorities: LookupPriorityOption[];
  statuses: LookupStatusOption[];
  loading: boolean;
  apiError: string;
  refreshData: () => Promise<void>;
  loadTicketAudit: (ticketId: number) => Promise<void>;
  loadAllHistory: (assignmentsOnly?: boolean) => Promise<void>;
  createTicket: (input: TicketInput, employeeId: number) => Promise<Ticket>;
  updateTicket: (id: number, input: Partial<TicketInput>) => Promise<void>;
  deleteTicket: (id: number) => Promise<void>;
  assignTicket: (id: number, agentId: number | null, actorId: number) => Promise<void>;
  changeStatus: (id: number, statusId: number, remarks: string, actorId: number) => Promise<void>;
  saveEmployee: (employee: EmployeeInput) => Promise<void>;
  deleteEmployee: (id: number) => Promise<void>;
  toggleEmployee: (id: number) => Promise<void>;
  saveCategory: (category: Partial<Category> & Pick<Category, "name" | "description">) => Promise<void>;
  deleteCategory: (id: number) => Promise<void>;
  markRead: (id: number) => void;
  markAllRead: (employeeId: number) => void;
  resetDemo: () => void;
}

const DataContext = createContext<DataContextValue | null>(null);

const emptyApiState: DemoState = {
  employees: [],
  categories: [],
  tickets: [],
  history: [],
  assignments: [],
  notifications: [],
};

function formatLookupLabel(name: string): string {
  const lower = name.replace(/_/g, " ").toLowerCase();
  return lower.charAt(0).toUpperCase() + lower.slice(1);
}

function loadDemoState(): DemoState {
  try {
    const saved = localStorage.getItem(STORAGE_KEY);
    return saved ? (JSON.parse(saved) as DemoState) : initialDemoState;
  } catch {
    return initialDemoState;
  }
}

function mergeEmployees(existing: Employee[], incoming: Employee[]): Employee[] {
  const byId = new Map<number, Employee>();
  for (const item of existing) byId.set(item.employee_id, item);
  for (const item of incoming) {
    const prev = byId.get(item.employee_id);
    byId.set(item.employee_id, prev ? { ...prev, ...item } : item);
  }
  return Array.from(byId.values());
}

export function DataProvider({ children }: { children: ReactNode }) {
  const { user } = useAuth();
  const [state, setState] = useState<DemoState>(() =>
    APP_MODE === "API" ? emptyApiState : loadDemoState(),
  );
  const [priorities, setPriorities] = useState<LookupPriorityOption[]>(PRIORITIES);
  const [statuses, setStatuses] = useState<LookupStatusOption[]>(STATUSES);
  const [loading, setLoading] = useState(false);
  const [apiError, setApiError] = useState("");

  const commit = useCallback((updater: (current: DemoState) => DemoState) => {
    setState((current) => {
      const next = updater(current);
      if (APP_MODE === "DEMO") {
        localStorage.setItem(STORAGE_KEY, JSON.stringify(next));
      }
      return next;
    });
  }, []);

  const nextId = <T,>(items: T[], key: keyof T) =>
    Math.max(0, ...items.map((item) => Number(item[key]))) + 1;

  const notify = (current: DemoState, employeeId: number, title: string, message: string) => ({
    ...current,
    notifications: [
      {
        id: nextId(current.notifications, "id"),
        employee_id: employeeId,
        title,
        message,
        read: false,
        created_at: new Date().toISOString(),
      },
      ...current.notifications,
    ],
  });

  const refreshData = useCallback(async () => {
    if (APP_MODE !== "API" || !user) return;
    setLoading(true);
    setApiError("");
    try {
      const [ticketsRes, categoriesRes, prioritiesRes, statusesRes, employeesRes] =
        await Promise.allSettled([
          ticketsApi.list({ page: 0, size: 100, sortBy: "updatedAt", sortDirection: "DESC" }),
          referenceApi.categories(),
          referenceApi.priorities(),
          referenceApi.statuses(),
          user.role === "ADMIN" ? employeesApi.list() : Promise.resolve(null),
        ]);

      const errors: string[] = [];

      const rawTickets =
        ticketsRes.status === "fulfilled" ? ticketsRes.value.data.content : [];
      if (ticketsRes.status === "rejected") {
        errors.push(
          ticketsRes.reason instanceof Error
            ? ticketsRes.reason.message
            : "Failed to load tickets.",
        );
      }

      const mappedCategories =
        categoriesRes.status === "fulfilled"
          ? categoriesRes.value.data.map(mapCategory)
          : null;
      if (categoriesRes.status === "rejected") {
        errors.push(
          categoriesRes.reason instanceof Error
            ? categoriesRes.reason.message
            : "Failed to load categories.",
        );
      }

      if (prioritiesRes.status === "fulfilled" && prioritiesRes.value.data.length > 0) {
        setPriorities(
          prioritiesRes.value.data.map((p) => ({
            id: p.priorityId,
            name: p.priorityName as Priority,
            label: formatLookupLabel(p.priorityName),
          })),
        );
      }

      if (statusesRes.status === "fulfilled" && statusesRes.value.data.length > 0) {
        setStatuses(
          statusesRes.value.data.map((s) => ({
            id: s.statusId,
            name: s.statusName as TicketStatus,
            label: formatLookupLabel(s.statusName),
          })),
        );
      }

      const mappedTickets = rawTickets.map(mapTicket);
      const summaryEmployees = collectSummariesFromTickets(rawTickets);
      const mappedEmployees =
        employeesRes.status === "fulfilled" && employeesRes.value
          ? employeesRes.value.data.map(mapEmployee)
          : mergeEmployees([user], summaryEmployees);

      setState((current) => ({
        ...current,
        tickets: ticketsRes.status === "fulfilled" ? mappedTickets : current.tickets,
        categories: mappedCategories ?? current.categories,
        employees: mergeEmployees(mappedEmployees, summaryEmployees),
      }));

      if (errors.length > 0) {
        setApiError(errors[0]);
      }
    } finally {
      setLoading(false);
    }
  }, [user]);

  useEffect(() => {
    if (APP_MODE !== "API") return;
    if (!user) {
      setState(emptyApiState);
      setApiError("");
      return;
    }
    refreshData().catch(() => {});
  }, [user, refreshData]);

  const loadTicketAudit = useCallback(async (ticketId: number) => {
    if (APP_MODE !== "API" || !user) return;
    const [statusRes, assignRes] = await Promise.all([
      ticketsApi.history(ticketId),
      ticketsApi.assignmentHistory(ticketId).catch(() => ({ data: [] })),
    ]);

    const mappedStatus = statusRes.data.map(mapStatusHistory);
    const mappedAssign = assignRes.data.map(mapAssignmentHistory);
    const actors = [
      ...statusRes.data.map((item) => mapEmployeeSummary(item.changedBy)),
      ...assignRes.data.flatMap((item) => [
        mapEmployeeSummary(item.changedBy),
        ...(item.previousAgent ? [mapEmployeeSummary(item.previousAgent)] : []),
        ...(item.newAgent ? [mapEmployeeSummary(item.newAgent)] : []),
      ]),
    ];

    setState((current) => ({
      ...current,
      employees: mergeEmployees(current.employees, actors),
      history: [
        ...current.history.filter((h) => h.ticket_id !== ticketId),
        ...mappedStatus,
      ],
      assignments: [
        ...current.assignments.filter((a) => a.ticket_id !== ticketId),
        ...mappedAssign,
      ],
    }));
  }, [user]);

  const loadAllHistory = useCallback(async (assignmentsOnly = false) => {
    if (APP_MODE !== "API" || !user || state.tickets.length === 0) return;
    const ticketIds = state.tickets.map((t) => t.ticket_id);
    if (assignmentsOnly) {
      const results = await Promise.all(
        ticketIds.map((id) => ticketsApi.assignmentHistory(id).catch(() => ({ data: [] }))),
      );
      const allRaw = results.flatMap((res) => res.data);
      const actors = allRaw.flatMap((item) => [
        mapEmployeeSummary(item.changedBy),
        ...(item.previousAgent ? [mapEmployeeSummary(item.previousAgent)] : []),
        ...(item.newAgent ? [mapEmployeeSummary(item.newAgent)] : []),
      ]);
      setState((current) => ({
        ...current,
        employees: mergeEmployees(current.employees, actors),
        assignments: allRaw.map(mapAssignmentHistory),
      }));
      return;
    }

    const results = await Promise.all(
      ticketIds.map((id) => ticketsApi.history(id).catch(() => ({ data: [] }))),
    );
    const allRaw = results.flatMap((res) => res.data);
    const actors = allRaw.map((item) => mapEmployeeSummary(item.changedBy));
    setState((current) => ({
      ...current,
      employees: mergeEmployees(current.employees, actors),
      history: allRaw.map(mapStatusHistory),
    }));
  }, [user, state.tickets]);

  const value: DataContextValue = {
    ...state,
    priorities,
    statuses,
    loading,
    apiError,
    refreshData,
    loadTicketAudit,
    loadAllHistory,
    createTicket: async (input, employeeId) => {
      if (APP_MODE === "API") {
        const { data } = await ticketsApi.create({
          title: input.title,
          description: input.description,
          categoryId: input.category_id,
          priorityId: input.priority_id,
        });
        const mapped = mapTicket(data);
        commit((current) => ({
          ...current,
          tickets: [mapped, ...current.tickets],
        }));
        loadTicketAudit(mapped.ticket_id).catch(() => {});
        return mapped;
      }

      const ticket: Ticket = {
        ...input,
        ticket_id: Math.max(1048, ...state.tickets.map((t) => t.ticket_id)) + 1,
        employee_id: employeeId,
        assigned_to_employee_id: null,
        status_id: 1,
        created_at: new Date().toISOString(),
        updated_at: new Date().toISOString(),
      };
      commit((current) => ({
        ...current,
        tickets: [ticket, ...current.tickets],
        history: [
          {
            history_id: nextId(current.history, "history_id"),
            ticket_id: ticket.ticket_id,
            previous_status_id: null,
            new_status_id: 1,
            changed_by_employee_id: employeeId,
            changed_at: ticket.created_at,
            remarks: "Ticket created",
          },
          ...current.history,
        ],
      }));
      return ticket;
    },
    updateTicket: async (id, input) => {
      if (APP_MODE === "API") {
        const existing = state.tickets.find((t) => t.ticket_id === id);
        if (!existing) throw new Error("Ticket not found.");
        const { data } = await ticketsApi.update(id, {
          title: input.title ?? existing.title,
          description: input.description ?? existing.description,
          categoryId: input.category_id ?? existing.category_id,
          priorityId: input.priority_id ?? existing.priority_id,
        });
        const mapped = mapTicket(data);
        commit((current) => ({
          ...current,
          tickets: current.tickets.map((t) => (t.ticket_id === id ? mapped : t)),
        }));
        return;
      }

      commit((current) => ({
        ...current,
        tickets: current.tickets.map((t) =>
          t.ticket_id === id ? { ...t, ...input, updated_at: new Date().toISOString() } : t,
        ),
      }));
    },
    deleteTicket: async (id) => {
      if (APP_MODE === "API") {
        await ticketsApi.remove(id);
        commit((current) => ({
          ...current,
          tickets: current.tickets.filter((t) => t.ticket_id !== id),
          history: current.history.filter((h) => h.ticket_id !== id),
          assignments: current.assignments.filter((a) => a.ticket_id !== id),
        }));
        return;
      }

      commit((current) => ({
        ...current,
        tickets: current.tickets.filter((t) => t.ticket_id !== id),
        history: current.history.filter((h) => h.ticket_id !== id),
        assignments: current.assignments.filter((a) => a.ticket_id !== id),
      }));
    },
    assignTicket: async (id, agentId, actorId) => {
      if (APP_MODE === "API") {
        const { data } =
          agentId !== null
            ? await ticketsApi.assign(id, { agentId })
            : await ticketsApi.unassign(id);
        const mapped = mapTicket(data);
        commit((current) => ({
          ...current,
          tickets: current.tickets.map((t) => (t.ticket_id === id ? mapped : t)),
        }));
        await loadTicketAudit(id);
        return;
      }

      commit((current) => {
        const ticket = current.tickets.find((t) => t.ticket_id === id);
        if (!ticket) return current;
        let next: DemoState = {
          ...current,
          tickets: current.tickets.map((t) =>
            t.ticket_id === id
              ? { ...t, assigned_to_employee_id: agentId, updated_at: new Date().toISOString() }
              : t,
          ),
          assignments: [
            {
              id: nextId(current.assignments, "id"),
              ticket_id: id,
              previous_agent_id: ticket.assigned_to_employee_id,
              new_agent_id: agentId,
              changed_by_employee_id: actorId,
              changed_at: new Date().toISOString(),
            },
            ...current.assignments,
          ],
        };
        if (agentId) {
          next = notify(next, agentId, "Ticket assigned", `Ticket #${id} has been assigned to you.`);
        }
        return next;
      });
    },
    changeStatus: async (id, statusId, remarks, actorId) => {
      if (APP_MODE === "API") {
        const { data } = await ticketsApi.updateStatus(id, { statusId, remarks });
        const mapped = mapTicket(data);
        commit((current) => ({
          ...current,
          tickets: current.tickets.map((t) => (t.ticket_id === id ? mapped : t)),
        }));
        await loadTicketAudit(id);
        return;
      }

      commit((current) => {
        const ticket = current.tickets.find((t) => t.ticket_id === id);
        if (!ticket || ticket.status_id === statusId) return current;
        let next: DemoState = {
          ...current,
          tickets: current.tickets.map((t) =>
            t.ticket_id === id
              ? { ...t, status_id: statusId, updated_at: new Date().toISOString() }
              : t,
          ),
          history: [
            {
              history_id: nextId(current.history, "history_id"),
              ticket_id: id,
              previous_status_id: ticket.status_id,
              new_status_id: statusId,
              changed_by_employee_id: actorId,
              changed_at: new Date().toISOString(),
              remarks,
            },
            ...current.history,
          ],
        };
        next = notify(next, ticket.employee_id, "Ticket status updated", `Ticket #${id} has a new status.`);
        return next;
      });
    },
    saveEmployee: async (employee) => {
      if (APP_MODE === "API") {
        if (employee.employee_id) {
          const { data } = await employeesApi.update(employee.employee_id, {
            name: employee.name,
            email: employee.email,
            role: employee.role,
            active: employee.active ?? true,
          });
          const mapped = mapEmployee(data);
          commit((current) => ({
            ...current,
            employees: current.employees.map((e) =>
              e.employee_id === mapped.employee_id ? mapped : e,
            ),
          }));
        } else {
          const { data } = await employeesApi.create({
            name: employee.name,
            email: employee.email,
            role: employee.role,
            active: employee.active ?? true,
            password: employee.password,
          });
          const mapped = mapEmployee(data);
          commit((current) => ({
            ...current,
            employees: [...current.employees, mapped],
          }));
        }
        return;
      }

      commit((current) => {
        const id = employee.employee_id || nextId(current.employees, "employee_id");
        const record: Employee = {
          employee_id: id,
          name: employee.name,
          email: employee.email,
          role: employee.role as Role,
          active: employee.active ?? true,
          department: employee.department || "General",
          title: employee.title || "Team member",
        };
        return {
          ...current,
          employees: employee.employee_id
            ? current.employees.map((e) => (e.employee_id === id ? record : e))
            : [...current.employees, record],
        };
      });
    },
    deleteEmployee: async (id) => {
      if (APP_MODE === "API") {
        await employeesApi.remove(id);
        commit((current) => ({
          ...current,
          employees: current.employees.filter((e) => e.employee_id !== id),
        }));
        return;
      }

      commit((current) => ({
        ...current,
        employees: current.employees.filter((e) => e.employee_id !== id),
        tickets: current.tickets.map((t) =>
          t.assigned_to_employee_id === id ? { ...t, assigned_to_employee_id: null } : t,
        ),
      }));
    },
    toggleEmployee: async (id) => {
      if (APP_MODE === "API") {
        const target = state.employees.find((e) => e.employee_id === id);
        if (!target) return;
        const { data } = await employeesApi.updateStatus(id, !target.active);
        const mapped = mapEmployee(data);
        commit((current) => ({
          ...current,
          employees: current.employees.map((e) => (e.employee_id === id ? mapped : e)),
        }));
        return;
      }

      commit((current) => ({
        ...current,
        employees: current.employees.map((e) =>
          e.employee_id === id ? { ...e, active: !e.active } : e,
        ),
      }));
    },
    saveCategory: async (category) => {
      if (APP_MODE === "API") {
        if (category.category_id) {
          const { data } = await referenceApi.updateCategory(category.category_id, {
            categoryName: category.name,
          });
          const mapped = mapCategory(data);
          commit((current) => ({
            ...current,
            categories: current.categories.map((c) =>
              c.category_id === mapped.category_id ? mapped : c,
            ),
          }));
        } else {
          const { data } = await referenceApi.createCategory({
            categoryName: category.name,
          });
          const mapped = mapCategory(data);
          commit((current) => ({
            ...current,
            categories: [...current.categories, mapped],
          }));
        }
        return;
      }

      commit((current) => {
        const id = category.category_id || nextId(current.categories, "category_id");
        const record = {
          category_id: id,
          name: category.name.toUpperCase(),
          description: category.description,
        };
        return {
          ...current,
          categories: category.category_id
            ? current.categories.map((c) => (c.category_id === id ? record : c))
            : [...current.categories, record],
        };
      });
    },
    deleteCategory: async (id) => {
      if (APP_MODE === "API") {
        await referenceApi.deleteCategory(id);
        commit((current) => ({
          ...current,
          categories: current.categories.filter((c) => c.category_id !== id),
        }));
        return;
      }

      commit((current) => ({
        ...current,
        categories: current.categories.filter((c) => c.category_id !== id),
      }));
    },
    markRead: (id) =>
      commit((current) => ({
        ...current,
        notifications: current.notifications.map((n) => (n.id === id ? { ...n, read: true } : n)),
      })),
    markAllRead: (employeeId) =>
      commit((current) => ({
        ...current,
        notifications: current.notifications.map((n) =>
          n.employee_id === employeeId ? { ...n, read: true } : n,
        ),
      })),
    resetDemo: () => {
      if (APP_MODE === "DEMO") {
        localStorage.removeItem(STORAGE_KEY);
        setState(initialDemoState);
      }
    },
  };

  return (
    <DataContext.Provider
      value={useMemo(
        () => value,
        [state, priorities, statuses, loading, apiError, refreshData, loadTicketAudit, loadAllHistory],
      )}
    >
      {children}
    </DataContext.Provider>
  );
}

export function useData() {
  const value = useContext(DataContext);
  if (!value) throw new Error("useData must be used within DataProvider");
  return value;
}
