import { Inbox } from "lucide-react";

export default function EmptyState({ title = "Nothing here yet", message = "Try changing your filters or create a new item.", action }: { title?: string; message?: string; action?: React.ReactNode }) {
  return (
    <div className="empty-state">
      <div className="empty-icon"><Inbox size={24} /></div>
      <h3>{title}</h3><p>{message}</p>{action}
    </div>
  );
}
