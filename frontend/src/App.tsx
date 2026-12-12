import { lazy, Suspense } from "react";
import { BrowserRouter, Navigate, Route, Routes } from "react-router-dom";
import ProtectedRoute from "./routes/ProtectedRoute";

const PortalLayout = lazy(() => import("./layouts/PortalLayout"));
const CategoriesPage = lazy(() => import("./pages/admin/CategoriesPage"));
const PeoplePage = lazy(() => import("./pages/admin/PeoplePage"));
const PriorityPage = lazy(() => import("./pages/admin/PriorityPage"));
const LoginPage = lazy(() => import("./pages/auth/LoginPage"));
const DashboardPage = lazy(() => import("./pages/DashboardPage"));
const HistoryPage = lazy(() => import("./pages/HistoryPage"));
const NotificationsPage = lazy(() => import("./pages/NotificationsPage"));
const ProfilePage = lazy(() => import("./pages/ProfilePage"));
const SettingsPage = lazy(() => import("./pages/SettingsPage"));
const TicketDetailsPage = lazy(() => import("./pages/TicketDetailsPage"));
const TicketsPage = lazy(() => import("./pages/TicketsPage"));

export default function App() {
  return (
    <BrowserRouter>
      <Suspense fallback={<div className="route-loader"><span className="spinner" /></div>}>
        <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route element={<ProtectedRoute />}>
          <Route element={<PortalLayout />}>
            <Route index element={<Navigate to="/dashboard" replace />} />
            <Route path="/dashboard" element={<DashboardPage />} />
            <Route path="/tickets" element={<TicketsPage />} />
            <Route path="/tickets/:id" element={<TicketDetailsPage />} />
            <Route path="/history" element={<HistoryPage />} />
            <Route path="/notifications" element={<NotificationsPage />} />
            <Route path="/profile" element={<ProfilePage />} />
            <Route path="/settings" element={<SettingsPage />} />
            <Route element={<ProtectedRoute roles={["ADMIN"]} />}>
              <Route path="/employees" element={<PeoplePage />} />
              <Route path="/agents" element={<PeoplePage agentsOnly />} />
              <Route path="/categories" element={<CategoriesPage />} />
              <Route path="/priorities" element={<PriorityPage />} />
              <Route path="/assignment-history" element={<HistoryPage assignments />} />
            </Route>
          </Route>
        </Route>
        <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </Suspense>
    </BrowserRouter>
  );
}
