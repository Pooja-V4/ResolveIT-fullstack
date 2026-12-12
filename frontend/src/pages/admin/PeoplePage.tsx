import { Edit3, Plus, Search, ShieldCheck, Trash2, UserCheck, UserX } from "lucide-react";
import { useMemo, useState, type FormEvent } from "react";
import ConfirmDialog from "../../components/ConfirmDialog";
import EmptyState from "../../components/EmptyState";
import Modal from "../../components/Modal";
import PageHeader from "../../components/PageHeader";
import { APP_MODE } from "../../config";
import { useAuth } from "../../contexts/AuthContext";
import { useData } from "../../contexts/DataContext";
import type { Employee, Role } from "../../types";

export default function PeoplePage({ agentsOnly = false }: { agentsOnly?: boolean }) {
  const { user } = useAuth();
  const data = useData();
  const [query, setQuery] = useState("");
  const [status, setStatus] = useState("ALL");
  const [editing, setEditing] = useState<Employee | null | undefined>(undefined);
  const [deleting, setDeleting] = useState<Employee | null>(null);
  const [actionError, setActionError] = useState("");
  const filtered = useMemo(() => data.employees.filter((item) => (!agentsOnly || item.role === "SUPPORT_AGENT") && `${item.name} ${item.email} ${item.department}`.toLowerCase().includes(query.toLowerCase()) && (status === "ALL" || (status === "ACTIVE") === item.active)), [data.employees, agentsOnly, query, status]);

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
      <PageHeader eyebrow="Administration" title={agentsOnly ? "Support agents" : "Employee management"} description={agentsOnly ? "Review agent availability, workload, and current assignments." : "Manage employee access, roles, and account status."} action={!agentsOnly && <button className="button primary" onClick={() => setEditing(null)}><Plus size={17} /> Add employee</button>} />
      {actionError && <div className="form-alert" role="alert" style={{ marginBottom: "1rem" }}>{actionError}</div>}
      {agentsOnly && <div className="agent-summary">{data.employees.filter((e) => e.role === "SUPPORT_AGENT").map((agent) => { const count = data.tickets.filter((t) => t.assigned_to_employee_id === agent.employee_id && t.status_id < 3).length; return <div className="agent-card" key={agent.employee_id}><div><span className="avatar">{agent.name.split(" ").map((v) => v[0]).join("")}</span><span><strong>{agent.name}</strong><small>{agent.title}</small></span><i className={agent.active ? "online" : ""} /></div><div><span>Active workload</span><strong>{count} <small>tickets</small></strong><div className="workload-bar"><i style={{ width: `${Math.min(100, count * 22)}%` }} /></div></div></div>; })}</div>}
      <section className="panel table-panel">
        <div className="toolbar"><div className="search-box"><Search size={18} /><input value={query} onChange={(e) => setQuery(e.target.value)} placeholder="Search people…" /></div><div className="toolbar-filters"><select value={status} onChange={(e) => setStatus(e.target.value)} aria-label="Filter account status"><option value="ALL">All statuses</option><option value="ACTIVE">Active</option><option value="INACTIVE">Inactive</option></select></div></div>
        {filtered.length ? <div className="table-wrap"><table><thead><tr><th>Employee</th><th>Department</th><th>Role</th><th>Status</th>{agentsOnly && <th>Assigned</th>}<th className="action-col">Actions</th></tr></thead><tbody>{filtered.map((employee) => <tr key={employee.employee_id}><td><div className="person-cell"><span className="avatar small">{employee.name.split(" ").map((v) => v[0]).join("")}</span><span><strong>{employee.name}</strong><small>{employee.email}</small></span></div></td><td>{employee.department}</td><td><span className="role-badge"><ShieldCheck size={14} />{employee.role.replace("_", " ")}</span></td><td><button className={`status-toggle ${employee.active ? "active" : ""}`} onClick={() => runAction(() => data.toggleEmployee(employee.employee_id))}>{employee.active ? <UserCheck size={15} /> : <UserX size={15} />}{employee.active ? "Active" : "Inactive"}</button></td>{agentsOnly && <td>{data.tickets.filter((t) => t.assigned_to_employee_id === employee.employee_id).length}</td>}<td className="row-actions"><button className="icon-button" title="Edit" onClick={() => setEditing(employee)}><Edit3 size={17} /></button>{!agentsOnly && employee.employee_id !== user?.employee_id && (APP_MODE === "API" || employee.employee_id > 3) && <button className="icon-button danger-ghost" title="Delete" onClick={() => setDeleting(employee)}><Trash2 size={17} /></button>}</td></tr>)}</tbody></table></div> : <EmptyState title="No people found" />}</section>
      <Modal open={editing !== undefined} title={editing ? "Edit employee" : "Add employee"} description={APP_MODE === "API" ? "Persists employee changes to PostgreSQL." : "Account changes are stored in demo mode."} onClose={() => setEditing(undefined)}><EmployeeForm employee={editing || undefined} onCancel={() => setEditing(undefined)} onSave={async (employee) => { await runAction(async () => { await data.saveEmployee(employee); setEditing(undefined); }); }} /></Modal>
      <ConfirmDialog open={Boolean(deleting)} title="Delete employee?" message={`Remove ${deleting?.name || "this employee"}? Employees with historical ticket or audit records cannot be deleted in API mode.`} confirmLabel="Delete employee" danger onClose={() => setDeleting(null)} onConfirm={async () => { const target = deleting; setDeleting(null); if (target) await runAction(() => data.deleteEmployee(target.employee_id)); }} />
    </>
  );
}

function EmployeeForm({ employee, onSave, onCancel }: { employee?: Employee; onSave: (value: Partial<Employee> & Pick<Employee, "name" | "email" | "role"> & { password?: string }) => Promise<void>; onCancel: () => void }) {
  const [value, setValue] = useState({ name: employee?.name || "", email: employee?.email || "", role: employee?.role || "EMPLOYEE" as Role, department: employee?.department || "WorkDesk", title: employee?.title || "Team member", active: employee?.active ?? true, password: "" });
  const submit = async (event: FormEvent) => {
    event.preventDefault();
    const payload = { ...employee, ...value, password: value.password.trim() || undefined };
    await onSave(payload);
  };
  return <form onSubmit={submit}><div className="form-grid"><div className="form-group"><label>Full name</label><input value={value.name} onChange={(e) => setValue({ ...value, name: e.target.value })} required autoFocus /></div><div className="form-group"><label>Email</label><input type="email" value={value.email} onChange={(e) => setValue({ ...value, email: e.target.value })} required /></div><div className="form-group"><label>Department</label><input value={value.department} onChange={(e) => setValue({ ...value, department: e.target.value })} required /></div><div className="form-group"><label>Job title</label><input value={value.title} onChange={(e) => setValue({ ...value, title: e.target.value })} required /></div><div className="form-group"><label>Role</label><select value={value.role} onChange={(e) => setValue({ ...value, role: e.target.value as Role })}><option value="EMPLOYEE">Employee</option><option value="SUPPORT_AGENT">Support agent</option><option value="ADMIN">Administrator</option></select></div><div className="form-group"><label>Status</label><select value={String(value.active)} onChange={(e) => setValue({ ...value, active: e.target.value === "true" })}><option value="true">Active</option><option value="false">Inactive</option></select></div>{!employee && APP_MODE === "API" && <div className="form-group"><label>Initial password (min 6 chars)</label><input type="password" minLength={6} value={value.password} onChange={(e) => setValue({ ...value, password: e.target.value })} placeholder="Required for login" required /></div>}</div><div className="modal-actions"><button type="button" className="button secondary" onClick={onCancel}>Cancel</button><button className="button primary">Save employee</button></div></form>;
}
