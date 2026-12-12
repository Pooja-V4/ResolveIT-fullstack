import { createContext, useContext, useMemo, useState, type ReactNode } from "react";
import { APP_MODE } from "../config";
import { demoCredentials, initialDemoState } from "../data/demo";
import type { Employee, Role } from "../types";

interface AuthContextValue {
  user: Employee | null;
  login: (email: string, password: string, role: Role) => Promise<void>;
  logout: () => void;
}
const AuthContext = createContext<AuthContextValue | null>(null);
const SESSION_KEY = "workdesk_session";

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<Employee | null>(() => {
    const id = Number(localStorage.getItem(SESSION_KEY));
    return initialDemoState.employees.find((item) => item.employee_id === id) || null;
  });

  const login = async (email: string, password: string, role: Role) => {
    if (APP_MODE === "API") throw new Error("API login DTO and token contract are not confirmed.");
    await new Promise((resolve) => setTimeout(resolve, 550));
    const credential = demoCredentials.find((item) => item.email === email && item.password === password);
    const employee = initialDemoState.employees.find((item) => item.employee_id === credential?.employeeId);
    if (!employee || employee.role !== role || !employee.active) throw new Error("Email, password, or selected portal is incorrect.");
    localStorage.setItem(SESSION_KEY, String(employee.employee_id));
    setUser(employee);
  };

  const logout = () => {
    localStorage.removeItem(SESSION_KEY);
    setUser(null);
  };
  return <AuthContext.Provider value={useMemo(() => ({ user, login, logout }), [user])}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const value = useContext(AuthContext);
  if (!value) throw new Error("useAuth must be used within AuthProvider");
  return value;
}
