import { ArrowDownAZ, ChevronLeft, ChevronRight, Filter, Plus, Search, SlidersHorizontal } from "lucide-react";
import { useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import EmptyState from "../components/EmptyState";
import Modal from "../components/Modal";
import PageHeader from "../components/PageHeader";
import { PriorityBadge, StatusBadge } from "../components/StatusBadge";
import TicketForm from "../components/TicketForm";
import { useAuth } from "../contexts/AuthContext";
import { useData } from "../contexts/DataContext";
import { PRIORITIES, STATUSES } from "../types";
import { formatDate } from "../utils/format";

export default function TicketsPage() {
  const { user } = useAuth();
  const data = useData();
  const navigate = useNavigate();
  const [createOpen, setCreateOpen] = useState(false);
  const [query, setQuery] = useState("");
  const [status, setStatus] = useState("ALL");
  const [priority, setPriority] = useState("ALL");
  const [sortDesc, setSortDesc] = useState(true);
  const [page, setPage] = useState(1);
  const pageSize = 6;
  if (!user) return null;
  const scoped = user.role === "ADMIN" ? data.tickets : user.role === "SUPPORT_AGENT" ? data.tickets.filter((t) => t.assigned_to_employee_id === user.employee_id) : data.tickets.filter((t) => t.employee_id === user.employee_id);
  const filtered = useMemo(() => scoped.filter((ticket) => {
    const matchesQuery = `${ticket.ticket_id} ${ticket.title}`.toLowerCase().includes(query.toLowerCase());
    return matchesQuery && (status === "ALL" || ticket.status_id === Number(status)) && (priority === "ALL" || ticket.priority_id === Number(priority));
  }).sort((a, b) => sortDesc ? b.updated_at.localeCompare(a.updated_at) : a.updated_at.localeCompare(b.updated_at)), [scoped, query, status, priority, sortDesc]);
  const pages = Math.max(1, Math.ceil(filtered.length / pageSize));
  const current = filtered.slice((Math.min(page, pages) - 1) * pageSize, Math.min(page, pages) * pageSize);
  const title = user.role === "ADMIN" ? "All tickets" : user.role === "SUPPORT_AGENT" ? "Assigned tickets" : "My tickets";
  return (
    <>
      <PageHeader eyebrow="Ticket management" title={title} description={user.role === "EMPLOYEE" ? "Create requests and follow every update from one place." : "Search, filter, and act on support requests."} action={user.role !== "SUPPORT_AGENT" && <button className="button primary" onClick={() => setCreateOpen(true)}><Plus size={17} /> New ticket</button>} />
      <section className="panel table-panel">
        <div className="toolbar">
          <div className="search-box"><Search size={18} /><input value={query} onChange={(e) => { setQuery(e.target.value); setPage(1); }} placeholder="Search tickets…" /></div>
          <div className="toolbar-filters"><div className="select-wrap"><Filter size={16} /><select value={status} onChange={(e) => { setStatus(e.target.value); setPage(1); }} aria-label="Filter by status"><option value="ALL">All statuses</option>{STATUSES.map((item) => <option key={item.id} value={item.id}>{item.label}</option>)}</select></div><div className="select-wrap"><SlidersHorizontal size={16} /><select value={priority} onChange={(e) => { setPriority(e.target.value); setPage(1); }} aria-label="Filter by priority"><option value="ALL">All priorities</option>{PRIORITIES.map((item) => <option key={item.id} value={item.id}>{item.label}</option>)}</select></div><button className="icon-button bordered" onClick={() => setSortDesc((v) => !v)} title="Reverse sort"><ArrowDownAZ size={18} /></button></div>
        </div>
        {current.length ? <div className="table-wrap"><table><thead><tr><th>Ticket</th>{user.role === "ADMIN" && <th>Requester</th>}<th>Category</th><th>Priority</th><th>Status</th><th>Assigned to</th><th>Updated</th></tr></thead><tbody>{current.map((ticket) => <tr key={ticket.ticket_id} onClick={() => navigate(`/tickets/${ticket.ticket_id}`)}><td><span className="ticket-cell"><small>#{ticket.ticket_id}</small><strong>{ticket.title}</strong></span></td>{user.role === "ADMIN" && <td>{data.employees.find((e) => e.employee_id === ticket.employee_id)?.name}</td>}<td>{data.categories.find((c) => c.category_id === ticket.category_id)?.name}</td><td><PriorityBadge priorityId={ticket.priority_id} /></td><td><StatusBadge statusId={ticket.status_id} /></td><td>{data.employees.find((e) => e.employee_id === ticket.assigned_to_employee_id)?.name || <span className="muted">Unassigned</span>}</td><td>{formatDate(ticket.updated_at)}</td></tr>)}</tbody></table></div> : <EmptyState title="No matching tickets" message="Clear a filter or try a different search term." />}
        <div className="pagination"><span>Showing {current.length ? (Math.min(page, pages) - 1) * pageSize + 1 : 0}–{Math.min(Math.min(page, pages) * pageSize, filtered.length)} of {filtered.length}</span><div><button className="icon-button bordered" disabled={page <= 1} onClick={() => setPage((v) => v - 1)}><ChevronLeft size={17} /></button><b>{Math.min(page, pages)} / {pages}</b><button className="icon-button bordered" disabled={page >= pages} onClick={() => setPage((v) => v + 1)}><ChevronRight size={17} /></button></div></div>
      </section>
      <Modal open={createOpen} title="Create a support ticket" description="New requests begin as open and unassigned." onClose={() => setCreateOpen(false)}><TicketForm onCancel={() => setCreateOpen(false)} onSave={async (values) => { const ticket = await data.createTicket(values, user.employee_id); setCreateOpen(false); navigate(`/tickets/${ticket.ticket_id}`); }} /></Modal>
    </>
  );
}
