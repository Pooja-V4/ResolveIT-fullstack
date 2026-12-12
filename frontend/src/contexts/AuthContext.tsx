import { createContext, useContext, useEffect, useMemo, useState, type ReactNode } from "react";
import { APP_MODE } from "../config";
import { demoCredentials, initialDemoState } from "../data/demo";
import { ACCESS_TOKEN_KEY, clearAuthTokens, REFRESH_TOKEN_KEY, setAuthTokens } from "../services/api";
import { authApi } from "../services/authApi";
import { mapEmployee } from "../services/mappers";
import type { Employee, Role } from "../types";

interface AuthContextValue {
  user: Employee | null;
  loading: boolean;
  login: (email: string, password: string, role: Role) => Promise<void>;
  logout: () => void;
}

const AuthContext = createContext<AuthContextValue | null>(null);
const SESSION_KEY = "workdesk_session";

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<Employee | null>(() => {
    if (APP_MODE === "API") return null;
    const id = Number(localStorage.getItem(SESSION_KEY));
    return initialDemoState.employees.find((item) => item.employee_id === id) || null;
  });
  const [loading, setLoading] = useState<boolean>(() => {
    return APP_MODE === "API" && Boolean(localStorage.getItem(ACCESS_TOKEN_KEY));
  });

  useEffect(() => {
    if (APP_MODE !== "API") return;
    const token = localStorage.getItem(ACCESS_TOKEN_KEY);
    if (!token) {
      setLoading(false);
      return;
    }
    let active = true;
    authApi
      .me()
      .then((res) => {
        if (active) setUser(mapEmployee(res.data));
      })
      .catch(() => {
        clearAuthTokens();
        if (active) setUser(null);
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const login = async (email: string, password: string, role: Role) => {
    if (APP_MODE === "API") {
      const { data } = await authApi.login({ email: email.trim(), password });
      if (data.employee.role !== role) {
        clearAuthTokens();
        throw new Error("Email, password, or selected portal is incorrect.");
      }
      if (!data.employee.active) {
        clearAuthTokens();
        throw new Error("Your employee account is deactivated.");
      }
      setAuthTokens(data.accessToken, data.refreshToken);
      setUser(mapEmployee(data.employee));
      return;
    }

    await new Promise((resolve) => setTimeout(resolve, 550));
    const credential = demoCredentials.find((item) => item.email === email && item.password === password);
    const employee = initialDemoState.employees.find((item) => item.employee_id === credential?.employeeId);
    if (!employee || employee.role !== role || !employee.active) {
      throw new Error("Email, password, or selected portal is incorrect.");
    }
    localStorage.setItem(SESSION_KEY, String(employee.employee_id));
    setUser(employee);
  };

  const logout = () => {
    if (APP_MODE === "API") {
      const refreshToken = localStorage.getItem(REFRESH_TOKEN_KEY) || undefined;
      authApi.logout(refreshToken ? { refreshToken } : undefined).catch(() => {});
      clearAuthTokens();
      setUser(null);
      return;
    }
    localStorage.removeItem(SESSION_KEY);
    setUser(null);
  };

  return (
    <AuthContext.Provider value={useMemo(() => ({ user, loading, login, logout }), [user, loading])}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const value = useContext(AuthContext);
  if (!value) throw new Error("useAuth must be used within AuthProvider");
  return value;
}
