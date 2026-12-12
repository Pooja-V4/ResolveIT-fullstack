import { PRIORITIES, STATUSES } from "../types";

export function StatusBadge({ statusId }: { statusId: number }) {
  const status = STATUSES.find((item) => item.id === statusId);
  return <span className={`badge status-${status?.name.toLowerCase()}`}>{status?.label || "Unknown"}</span>;
}

export function PriorityBadge({ priorityId }: { priorityId: number }) {
  const priority = PRIORITIES.find((item) => item.id === priorityId);
  return <span className={`priority priority-${priority?.name.toLowerCase()}`}><i />{priority?.label || "Unknown"}</span>;
}
