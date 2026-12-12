import { Bell, CheckCheck, Circle } from "lucide-react";
import EmptyState from "../components/EmptyState";
import PageHeader from "../components/PageHeader";
import { useAuth } from "../contexts/AuthContext";
import { useData } from "../contexts/DataContext";
import { formatDateTime } from "../utils/format";

export default function NotificationsPage() {
  const { user } = useAuth();
  const data = useData();
  if (!user) return null;
  const items = data.notifications.filter((item) => item.employee_id === user.employee_id).sort((a, b) => b.created_at.localeCompare(a.created_at));
  const unread = items.filter((item) => !item.read).length;
  return <>
    <PageHeader eyebrow="Inbox" title="Notifications" description={`${unread} unread update${unread === 1 ? "" : "s"} in your workspace.`} action={<button className="button secondary" disabled={!unread} onClick={() => data.markAllRead(user.employee_id)}><CheckCheck size={17} /> Mark all as read</button>} />
    <section className="panel notification-list">{items.length ? items.map((item) => <button key={item.id} className={`notification-item ${!item.read ? "unread" : ""}`} onClick={() => data.markRead(item.id)}><span className="notification-icon"><Bell size={18} /></span><span><strong>{item.title}</strong><p>{item.message}</p><small>{formatDateTime(item.created_at)}</small></span>{!item.read && <Circle size={9} fill="currentColor" />}</button>) : <EmptyState title="All quiet" message="Updates about tickets and assignments will appear here." />}</section>
  </>;
}
