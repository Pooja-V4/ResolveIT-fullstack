import { ArrowRight, BookOpen, UserCheck } from "lucide-react";
import { useEffect } from "react";
import { useNavigate } from "react-router-dom";
import EmptyState from "../components/EmptyState";
import PageHeader from "../components/PageHeader";
import { StatusBadge } from "../components/StatusBadge";
import { useAuth } from "../contexts/AuthContext";
import { useData } from "../contexts/DataContext";
import { formatDateTime } from "../utils/format";

export default function HistoryPage({ assignments = false }: { assignments?: boolean }) {
  const { user } = useAuth();
  const data = useData();
  const navigate = useNavigate();

  useEffect(() => {
    if (user && data.tickets.length > 0) {
      data.loadAllHistory(assignments).catch(() => {});
    }
  }, [user?.employee_id, assignments, data.tickets.length]);

  if (!user) return null;
  const allowedIds = new Set((user.role === "ADMIN" ? data.tickets : user.role === "SUPPORT_AGENT" ? data.tickets.filter((t) => t.assigned_to_employee_id === user.employee_id) : data.tickets.filter((t) => t.employee_id === user.employee_id)).map((t) => t.ticket_id));
  if (assignments) {
    const items = data.assignments.filter((item) => allowedIds.has(item.ticket_id)).sort((a, b) => b.changed_at.localeCompare(a.changed_at));
    return <><PageHeader eyebrow="Audit trail" title="Assignment history" description="History of agent assignment, reassignment, and unassignment." /><section className="panel audit-list">{items.length ? items.map((item) => <button key={item.id} onClick={() => navigate(`/tickets/${item.ticket_id}`)}><span className="audit-icon"><UserCheck size={18} /></span><span><strong>Ticket #{item.ticket_id}</strong><p>{data.employees.find((e) => e.employee_id === item.previous_agent_id)?.name || "Unassigned"} <ArrowRight size={13} /> {data.employees.find((e) => e.employee_id === item.new_agent_id)?.name || "Unassigned"}</p><small>{formatDateTime(item.changed_at)} · by {data.employees.find((e) => e.employee_id === item.changed_by_employee_id)?.name}</small></span></button>) : <EmptyState />}</section></>;
  }
  const items = data.history.filter((item) => allowedIds.has(item.ticket_id)).sort((a, b) => b.changed_at.localeCompare(a.changed_at));
  return <><PageHeader eyebrow="Audit trail" title="Status history" description="Every status transition and support remark in one view." /><section className="panel audit-list">{items.length ? items.map((item) => <button key={item.history_id} onClick={() => navigate(`/tickets/${item.ticket_id}`)}><span className="audit-icon"><BookOpen size={18} /></span><span><strong>Ticket #{item.ticket_id}</strong><p><StatusBadge statusId={item.new_status_id} /> {item.remarks}</p><small>{formatDateTime(item.changed_at)} · by {data.employees.find((e) => e.employee_id === item.changed_by_employee_id)?.name}</small></span></button>) : <EmptyState />}</section></>;
}
