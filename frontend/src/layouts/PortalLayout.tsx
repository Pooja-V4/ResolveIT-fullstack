import {
  Bell, BookOpen, ChevronDown, CircleHelp, Grid2X2, Headphones, LayoutDashboard,
  ListChecks, LogOut, Menu, Moon, Settings, Sun, Tags, Ticket, UserRound, Users, X,
} from "lucide-react";
import { useState } from "react";
import { NavLink, Outlet, useLocation, useNavigate } from "react-router-dom";
import { APP_MODE } from "../config";
import { useAuth } from "../contexts/AuthContext";
import { useData } from "../contexts/DataContext";
import { useTheme } from "../contexts/ThemeContext";

const roleLabels = { EMPLOYEE: "Employee portal", SUPPORT_AGENT: "Support portal", ADMIN: "Admin console" };

export default function PortalLayout() {
  const { user, logout } = useAuth();
  const { notifications } = useData();
  const { theme, toggleTheme } = useTheme();
  const [mobileOpen, setMobileOpen] = useState(false);
  const navigate = useNavigate();
  const location = useLocation();
  if (!user) return null;
  const unread = notifications.filter((n) => n.employee_id === user.employee_id && !n.read).length;
  const links = user.role === "ADMIN"
    ? [
        ["/dashboard", "Dashboard", LayoutDashboard], ["/tickets", "All tickets", Ticket],
        ["/employees", "Employees", Users], ["/agents", "Support agents", Headphones],
        ["/categories", "Categories", Tags], ["/priorities", "Priority view", Grid2X2],
        ["/history", "Status history", ListChecks], ["/assignment-history", "Assignment history", BookOpen],
      ]
    : user.role === "SUPPORT_AGENT"
      ? [["/dashboard", "Dashboard", LayoutDashboard], ["/tickets", "Assigned tickets", Ticket], ["/history", "Ticket history", ListChecks]]
      : [["/dashboard", "Dashboard", LayoutDashboard], ["/tickets", "My tickets", Ticket], ["/history", "Status history", ListChecks]];
  const close = () => setMobileOpen(false);
  return (
    <div className="app-shell">
      {mobileOpen && <button className="sidebar-scrim" aria-label="Close navigation" onClick={close} />}
      <aside className={`sidebar ${mobileOpen ? "open" : ""}`}>
        <div className="brand"><div className="brand-mark"><span /><span /><span /></div><div><strong>WORKDESK</strong><small>{roleLabels[user.role]}</small></div><button className="mobile-close icon-button" onClick={close}><X size={20} /></button></div>
        <nav className="main-nav" aria-label="Main navigation">
          <span className="nav-label">Workspace</span>
          {links.map(([to, label, Icon]) => <NavLink to={to as string} key={to as string} onClick={close} className={({ isActive }) => isActive ? "active" : ""}><Icon size={18} /><span>{label as string}</span></NavLink>)}
          <span className="nav-label nav-label-spaced">Personal</span>
          <NavLink to="/notifications" onClick={close} className={({ isActive }) => isActive ? "active" : ""}><Bell size={18} /><span>Notifications</span>{unread > 0 && <b className="nav-count">{unread}</b>}</NavLink>
          <NavLink to="/profile" onClick={close} className={({ isActive }) => isActive ? "active" : ""}><UserRound size={18} /><span>Profile</span></NavLink>
          <NavLink to="/settings" onClick={close} className={({ isActive }) => isActive ? "active" : ""}><Settings size={18} /><span>Settings</span></NavLink>
        </nav>
        <div className="sidebar-help"><CircleHelp size={19} /><div><strong>Need help?</strong><span>Visit the internal IT guide</span></div></div>
        <button className="sidebar-user" onClick={() => navigate("/profile")}><span className="avatar">{user.name.split(" ").map((v) => v[0]).join("")}</span><span><strong>{user.name}</strong><small>{user.title}</small></span><ChevronDown size={16} /></button>
      </aside>
      <div className="workspace">
        <header className="topbar">
          <div className="topbar-left"><button className="mobile-menu icon-button" onClick={() => setMobileOpen(true)}><Menu size={21} /></button><div className="breadcrumb"><span>WorkDesk</span><b>/</b><strong>{location.pathname.split("/")[1]?.replace("-", " ") || "dashboard"}</strong></div></div>
          <div className="topbar-actions">
            <span className="mode-pill"><i /> {APP_MODE === "API" ? "API mode" : "Demo mode"}</span>
            <button className="icon-button" onClick={toggleTheme} title={`Use ${theme === "light" ? "dark" : "light"} theme`}>{theme === "light" ? <Moon size={19} /> : <Sun size={19} />}</button>
            <button className="icon-button notification-button" onClick={() => navigate("/notifications")}><Bell size={19} />{unread > 0 && <span />}</button>
            <button className="logout-button" onClick={() => { logout(); navigate("/login"); }}><LogOut size={17} /><span>Sign out</span></button>
          </div>
        </header>
        <main className="content"><Outlet /></main>
      </div>
    </div>
  );
}
