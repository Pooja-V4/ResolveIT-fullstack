import { ArrowLeft, Calendar, Edit3, MessageSquareText, Trash2, UserCheck, UserRound } from "lucide-react";
import { useEffect, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import ConfirmDialog from "../components/ConfirmDialog";
import EmptyState from "../components/EmptyState";
import Modal from "../components/Modal";
import { PriorityBadge, StatusBadge } from "../components/StatusBadge";
import TicketForm from "../components/TicketForm";
import { useAuth } from "../contexts/AuthContext";
import { useData } from "../contexts/DataContext";
import { STATUSES } from "../types";
import { formatDateTime } from "../utils/format";

export default function TicketDetailsPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { user } = useAuth();
  const data = useData();
  const ticket = data.tickets.find((item) => item.ticket_id === Number(id));
  const [editOpen, setEditOpen] = useState(false);
  const [deleteOpen, setDeleteOpen] = useState(false);
  const [statusOpen, setStatusOpen] = useState(false);
  const [nextStatus, setNextStatus] = useState(ticket?.status_id || 1);
  const [remarks, setRemarks] = useState("");
  const [actionError, setActionError] = useState("");

  useEffect(() => {
    if (ticket) {
      data.loadTicketAudit(ticket.ticket_id).catch(() => {});
    }
  }, [ticket?.ticket_id]);

  if (!user) return null;
  const hasAccess = ticket && (user.role === "ADMIN" || ticket.employee_id === user.employee_id || ticket.assigned_to_employee_id === user.employee_id);
  if (!ticket || !hasAccess) return <EmptyState title="Ticket not available" message="It may have been removed or you do not have access." action={<button className="button secondary" onClick={() => navigate("/tickets")}>Back to tickets</button>} />;
  const requester = data.employees.find((e) => e.employee_id === ticket.employee_id);
  const agent = data.employees.find((e) => e.employee_id === ticket.assigned_to_employee_id);
  const activeAgents = data.employees.filter((e) => e.role === "SUPPORT_AGENT" && e.active);
  const history = data.history.filter((h) => h.ticket_id === ticket.ticket_id).sort((a, b) => b.changed_at.localeCompare(a.changed_at));
  const assignmentHistory = data.assignments.filter((a) => a.ticket_id === ticket.ticket_id).sort((a, b) => b.changed_at.localeCompare(a.changed_at));

  const runAction = async (fn: () => Promise<void>) => {
    setActionError("");
    try {
      await fn();
    } catch (err) {
      setActionError(err instanceof Error ? err.message : "Action failed.");
    }
  };

  return (
    <>
      <button className="back-button" onClick={() => navigate("/tickets")}><ArrowLeft size={17} /> Back to tickets</button>
      {actionError && <div className="form-alert" role="alert" style={{ marginBottom: "1rem" }}>{actionError}</div>}
      <div className="detail-heading">
        <div><div className="detail-meta"><span>Ticket #{ticket.ticket_id}</span><StatusBadge statusId={ticket.status_id} /><PriorityBadge priorityId={ticket.priority_id} /></div><h1>{ticket.title}</h1><p>Created {formatDateTime(ticket.created_at)} by {requester?.name}</p></div>
        <div className="page-actions">
          {(user.role === "ADMIN" || user.role === "EMPLOYEE") && <button className="button secondary" onClick={() => setEditOpen(true)}><Edit3 size={17} /> Edit</button>}
          {user.role !== "EMPLOYEE" && <button className="button primary" onClick={() => { setNextStatus(ticket.status_id); setStatusOpen(true); }}><MessageSquareText size={17} /> Update status</button>}
          {user.role === "ADMIN" && <button className="icon-button danger-ghost" onClick={() => setDeleteOpen(true)} title="Delete ticket"><Trash2 size={18} /></button>}
        </div>
      </div>
      <div className="detail-grid">
        <div className="detail-main">
          <section className="panel detail-card"><div className="panel-heading"><h2>Issue description</h2></div><p className="ticket-description">{ticket.description}</p><div className="detail-tags"><span><b>Category</b>{data.categories.find((c) => c.category_id === ticket.category_id)?.name}</span><span><b>Last updated</b>{formatDateTime(ticket.updated_at)}</span></div></section>
          <section className="panel timeline-card"><div className="panel-heading"><div><h2>Status history</h2><p>A complete record of progress and remarks</p></div></div>{history.length ? <div className="timeline">{history.map((item, index) => { const actor = data.employees.find((e) => e.employee_id === item.changed_by_employee_id); return <div className="timeline-item" key={item.history_id}><div className={`timeline-dot ${index === 0 ? "current" : ""}`} /><div><div className="timeline-top"><StatusBadge statusId={item.new_status_id} /><time>{formatDateTime(item.changed_at)}</time></div><p>{item.remarks || "Status updated"}</p><small>Updated by {actor?.name || "Unknown"}</small></div></div>; })}</div> : <EmptyState />}</section>
          {user.role === "ADMIN" && <section className="panel timeline-card"><div className="panel-heading"><div><h2>Assignment history</h2><p>Audit log of agent assignments and unassignments</p></div></div>{assignmentHistory.length ? <div className="assignment-list">{assignmentHistory.map((item) => <div key={item.id}><UserCheck size={17} /><span><strong>{data.employees.find((e) => e.employee_id === item.new_agent_id)?.name || "Unassigned"}</strong><small>changed by {data.employees.find((e) => e.employee_id === item.changed_by_employee_id)?.name}</small></span><time>{formatDateTime(item.changed_at)}</time></div>)}</div> : <EmptyState title="No assignment changes" />}</section>}
        </div>
        <aside className="detail-sidebar">
          <section className="panel info-card"><h2>People</h2><div className="person-row"><span className="avatar small">{requester?.name.split(" ").map((v) => v[0]).join("")}</span><span><small>Requested by</small><strong>{requester?.name}</strong></span></div><div className="person-row"><span className="avatar small agent-avatar"><UserRound size={16} /></span><span><small>Assigned to</small><strong>{agent?.name || "Not assigned"}</strong></span></div></section>
          {user.role === "ADMIN" && <section className="panel info-card"><h2>Assignment</h2><label htmlFor="assign-agent">Support agent</label><select id="assign-agent" value={ticket.assigned_to_employee_id || ""} onChange={(e) => runAction(() => data.assignTicket(ticket.ticket_id, e.target.value ? Number(e.target.value) : null, user.employee_id))}><option value="">Unassigned</option>{activeAgents.map((item) => <option key={item.employee_id} value={item.employee_id}>{item.name}</option>)}</select><small className="helper">Only active support agents can be assigned.</small></section>}
          <section className="panel info-card"><h2>Dates</h2><div className="date-row"><Calendar size={17} /><span><small>Created</small><strong>{formatDateTime(ticket.created_at)}</strong></span></div><div className="date-row"><Calendar size={17} /><span><small>Last updated</small><strong>{formatDateTime(ticket.updated_at)}</strong></span></div></section>
        </aside>
      </div>
      <Modal open={editOpen} title="Edit ticket" description="Update the request details." onClose={() => setEditOpen(false)}><TicketForm ticket={ticket} onCancel={() => setEditOpen(false)} onSave={async (values) => { await runAction(async () => { await data.updateTicket(ticket.ticket_id, values); setEditOpen(false); }); }} /></Modal>
      <Modal open={statusOpen} title="Update ticket status" description="Add a clear note so everyone understands the progress." onClose={() => setStatusOpen(false)}>
        <form onSubmit={async (e) => { e.preventDefault(); if (remarks.trim()) { await runAction(async () => { await data.changeStatus(ticket.ticket_id, nextStatus, remarks.trim(), user.employee_id); setStatusOpen(false); setRemarks(""); }); } }}>
          <div className="form-group"><label htmlFor="new-status">New status</label><select id="new-status" value={nextStatus} onChange={(e) => setNextStatus(Number(e.target.value))}>{STATUSES.map((item) => <option key={item.id} value={item.id}>{item.label}</option>)}</select></div>
          <div className="form-group"><label htmlFor="remarks">Remarks</label><textarea id="remarks" rows={4} value={remarks} onChange={(e) => setRemarks(e.target.value)} placeholder="What changed or what happens next?" required /></div>
          <div className="modal-actions"><button type="button" className="button secondary" onClick={() => setStatusOpen(false)}>Cancel</button><button className="button primary" disabled={!remarks.trim() || nextStatus === ticket.status_id}>Update status</button></div>
        </form>
      </Modal>
      <ConfirmDialog open={deleteOpen} title="Delete this ticket?" message="Tickets with existing audit history cannot be deleted in API mode." confirmLabel="Delete ticket" danger onClose={() => setDeleteOpen(false)} onConfirm={async () => { setDeleteOpen(false); await runAction(async () => { await data.deleteTicket(ticket.ticket_id); navigate("/tickets"); }); }} />
    </>
  );
}
