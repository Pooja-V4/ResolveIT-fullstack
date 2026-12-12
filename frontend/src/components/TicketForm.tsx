import { useState, type FormEvent } from "react";
import { useData } from "../contexts/DataContext";
import { PRIORITIES, type Ticket } from "../types";

export default function TicketForm({ ticket, onSave, onCancel }: { ticket?: Ticket; onSave: (values: Pick<Ticket, "title" | "description" | "category_id" | "priority_id">) => void; onCancel: () => void }) {
  const { categories } = useData();
  const [values, setValues] = useState({ title: ticket?.title || "", description: ticket?.description || "", category_id: ticket?.category_id || categories[0]?.category_id || 1, priority_id: ticket?.priority_id || 2 });
  const [errors, setErrors] = useState<Record<string, string>>({});
  const submit = (event: FormEvent) => {
    event.preventDefault();
    const next: Record<string, string> = {};
    if (values.title.trim().length < 5) next.title = "Use at least 5 characters.";
    if (values.description.trim().length < 15) next.description = "Tell support a little more (15 characters minimum).";
    setErrors(next);
    if (!Object.keys(next).length) onSave({ ...values, title: values.title.trim(), description: values.description.trim() });
  };
  return (
    <form onSubmit={submit}>
      <div className="form-group"><label htmlFor="ticket-title">Issue title</label><input id="ticket-title" value={values.title} onChange={(e) => setValues({ ...values, title: e.target.value })} placeholder="A short summary of the issue" autoFocus />{errors.title && <span className="field-error">{errors.title}</span>}</div>
      <div className="form-group"><label htmlFor="ticket-description">Description</label><textarea id="ticket-description" rows={5} value={values.description} onChange={(e) => setValues({ ...values, description: e.target.value })} placeholder="What happened, when it started, and what you already tried" />{errors.description && <span className="field-error">{errors.description}</span>}</div>
      <div className="form-grid">
        <div className="form-group"><label htmlFor="ticket-category">Category</label><select id="ticket-category" value={values.category_id} onChange={(e) => setValues({ ...values, category_id: Number(e.target.value) })}>{categories.map((category) => <option value={category.category_id} key={category.category_id}>{category.name}</option>)}</select></div>
        <div className="form-group"><label htmlFor="ticket-priority">Priority</label><select id="ticket-priority" value={values.priority_id} onChange={(e) => setValues({ ...values, priority_id: Number(e.target.value) })}>{PRIORITIES.map((priority) => <option value={priority.id} key={priority.id}>{priority.label}</option>)}</select></div>
      </div>
      <div className="modal-actions"><button type="button" className="button secondary" onClick={onCancel}>Cancel</button><button className="button primary" type="submit">{ticket ? "Save changes" : "Create ticket"}</button></div>
    </form>
  );
}
