import { Activity, ArrowRight, CheckCircle2, CircleDot, Clock3, Inbox, Plus, TicketCheck, Users } from "lucide-react";
import type { LucideIcon } from "lucide-react";
import { useState } from "react";
import { Bar, BarChart, CartesianGrid, Cell, Pie, PieChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import Modal from "../components/Modal";
import PageHeader from "../components/PageHeader";
import { PriorityBadge, StatusBadge } from "../components/StatusBadge";
import TicketForm from "../components/TicketForm";
import { useAuth } from "../contexts/AuthContext";
import { useData } from "../contexts/DataContext";
import { PRIORITIES, STATUSES } from "../types";
import { formatDate, getGreeting } from "../utils/format";
import { useNavigate } from "react-router-dom";

const chartColors = ["#5b5bd6", "#e59a45", "#35a67c", "#6b7280"];

export default function DashboardPage() {
  const { user } = useAuth();
  const data = useData();
  const navigate = useNavigate();
  const [createOpen, setCreateOpen] = useState(false);
  if (!user) return null;
  const visible = user.role === "ADMIN" ? data.tickets : user.role === "SUPPORT_AGENT" ? data.tickets.filter((t) => t.assigned_to_employee_id === user.employee_id) : data.tickets.filter((t) => t.employee_id === user.employee_id);
  const statusData = STATUSES.map((status) => ({ name: status.label, value: visible.filter((t) => t.status_id === status.id).length }));
  const priorityData = PRIORITIES.map((priority) => ({ name: priority.label, count: visible.filter((t) => t.priority_id === priority.id).length }));
  const stats: [string, number, LucideIcon, string][] = user.role === "ADMIN"
    ? [
        ["Total tickets", data.tickets.length, TicketCheck, "accent"], ["Open tickets", statusData[0].value, CircleDot, "blue"],
        ["In progress", statusData[1].value, Clock3, "amber"], ["Unassigned", data.tickets.filter((t) => !t.assigned_to_employee_id).length, Inbox, "rose"],
        ["Employees", data.employees.filter((e) => e.role === "EMPLOYEE").length, Users, "violet"], ["Active agents", data.employees.filter((e) => e.role === "SUPPORT_AGENT" && e.active).length, Activity, "green"],
      ]
    : [
        [user.role === "SUPPORT_AGENT" ? "Assigned total" : "Total tickets", visible.length, TicketCheck, "accent"],
        ["Open", statusData[0].value, CircleDot, "blue"], ["In progress", statusData[1].value, Clock3, "amber"],
        ["Resolved", statusData[2].value, CheckCircle2, "green"], ["Closed", statusData[3].value, TicketCheck, "slate"],
      ];
  return (
    <>
      <PageHeader eyebrow={`${getGreeting()}, ${user.name.split(" ")[0]}`} title={user.role === "ADMIN" ? "Operations overview" : user.role === "SUPPORT_AGENT" ? "Your support queue" : "Your support workspace"} description={user.role === "ADMIN" ? "Monitor service health, workload, and the latest activity across WorkDesk." : "A quick view of requests that need your attention today."} action={user.role === "EMPLOYEE" && <button className="button primary" onClick={() => setCreateOpen(true)}><Plus size={17} /> Create ticket</button>} />
      <div className={`stats-grid ${user.role === "ADMIN" ? "admin-stats" : ""}`}>
        {stats.map(([label, value, Icon, tone]) => <div className="stat-card" key={label as string}><div className={`stat-icon ${tone}`}><Icon size={20} /></div><div><span>{label as string}</span><strong>{value as number}</strong></div><small>{label === "Total tickets" || label === "Assigned total" ? "All time" : "Current"}</small></div>)}
      </div>
      <div className="dashboard-grid">
        <section className="panel chart-panel">
          <div className="panel-heading"><div><h2>Ticket status</h2><p>Current distribution across your view</p></div><span className="panel-total">{visible.length} total</span></div>
          <div className="donut-wrap">
            <ResponsiveContainer width="55%" height={240}><PieChart><Pie data={statusData} dataKey="value" innerRadius={65} outerRadius={88} paddingAngle={4} stroke="none">{statusData.map((_, index) => <Cell fill={chartColors[index]} key={index} />)}</Pie><Tooltip /></PieChart></ResponsiveContainer>
            <div className="chart-legend">{statusData.map((item, index) => <div key={item.name}><i style={{ background: chartColors[index] }} /><span>{item.name}</span><strong>{item.value}</strong></div>)}</div>
          </div>
        </section>
        <section className="panel chart-panel">
          <div className="panel-heading"><div><h2>Priority mix</h2><p>Workload by urgency</p></div></div>
          <ResponsiveContainer width="100%" height={240}><BarChart data={priorityData} margin={{ top: 18, right: 8, bottom: 0, left: -24 }}><CartesianGrid strokeDasharray="3 3" vertical={false} stroke="var(--border)" /><XAxis dataKey="name" axisLine={false} tickLine={false} tick={{ fill: "var(--muted)", fontSize: 12 }} /><YAxis allowDecimals={false} axisLine={false} tickLine={false} tick={{ fill: "var(--muted)", fontSize: 12 }} /><Tooltip cursor={{ fill: "var(--surface-2)" }} /><Bar dataKey="count" fill="#5b5bd6" radius={[7, 7, 0, 0]} maxBarSize={56} /></BarChart></ResponsiveContainer>
        </section>
      </div>
      <section className="panel recent-panel">
        <div className="panel-heading"><div><h2>{user.role === "ADMIN" ? "Recent tickets" : "Recent work"}</h2><p>Latest updates in your workspace</p></div><button className="text-button" onClick={() => navigate("/tickets")}>View all <ArrowRight size={16} /></button></div>
        <div className="table-wrap"><table><thead><tr><th>Ticket</th><th>Category</th><th>Priority</th><th>Status</th><th>Updated</th></tr></thead><tbody>{visible.slice(0, 5).map((ticket) => <tr key={ticket.ticket_id} onClick={() => navigate(`/tickets/${ticket.ticket_id}`)}><td><span className="ticket-cell"><small>#{ticket.ticket_id}</small><strong>{ticket.title}</strong></span></td><td>{data.categories.find((c) => c.category_id === ticket.category_id)?.name}</td><td><PriorityBadge priorityId={ticket.priority_id} /></td><td><StatusBadge statusId={ticket.status_id} /></td><td>{formatDate(ticket.updated_at)}</td></tr>)}</tbody></table></div>
      </section>
      <Modal open={createOpen} title="Create a support ticket" description="Give the support team enough detail to get started." onClose={() => setCreateOpen(false)}><TicketForm onCancel={() => setCreateOpen(false)} onSave={async (values) => { const ticket = await data.createTicket(values, user.employee_id); setCreateOpen(false); navigate(`/tickets/${ticket.ticket_id}`); }} /></Modal>
    </>
  );
}
