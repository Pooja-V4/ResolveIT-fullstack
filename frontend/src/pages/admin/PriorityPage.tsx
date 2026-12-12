import { AlertTriangle, ArrowRight, Circle } from "lucide-react";
import { useNavigate } from "react-router-dom";
import PageHeader from "../../components/PageHeader";
import { StatusBadge } from "../../components/StatusBadge";
import { useData } from "../../contexts/DataContext";
import { PRIORITIES } from "../../types";

const tones = ["low", "medium", "high"];
export default function PriorityPage() {
  const data = useData();
  const navigate = useNavigate();
  return <><PageHeader eyebrow="Operations" title="Priority view" description="Review open workload grouped by urgency. Priority values are read-only." /><div className="priority-columns">{PRIORITIES.slice().reverse().map((priority) => { const tickets = data.tickets.filter((t) => t.priority_id === priority.id && t.status_id < 4); return <section key={priority.id} className="priority-column"><header><span className={`priority-column-icon ${tones[priority.id - 1]}`}>{priority.id === 3 ? <AlertTriangle size={17} /> : <Circle size={14} />}</span><h2>{priority.label}</h2><b>{tickets.length}</b></header><div>{tickets.map((ticket) => <button key={ticket.ticket_id} onClick={() => navigate(`/tickets/${ticket.ticket_id}`)}><small>#{ticket.ticket_id}</small><strong>{ticket.title}</strong><span><StatusBadge statusId={ticket.status_id} /><ArrowRight size={15} /></span></button>)}</div></section>; })}</div></>;
}
