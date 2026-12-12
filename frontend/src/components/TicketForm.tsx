import { useEffect, useState, type FormEvent } from "react";
import { useData } from "../contexts/DataContext";
import type { Ticket } from "../types";

export default function TicketForm({
  ticket,
  onSave,
  onCancel,
}: {
  ticket?: Ticket;
  onSave: (values: Pick<Ticket, "title" | "description" | "category_id" | "priority_id">) => Promise<void> | void;
  onCancel: () => void;
}) {
  const { categories, priorities, apiError, refreshData, loading } = useData();
  const [values, setValues] = useState({
    title: ticket?.title || "",
    description: ticket?.description || "",
    category_id: ticket?.category_id || categories[0]?.category_id || 0,
    priority_id: ticket?.priority_id || priorities[1]?.id || priorities[0]?.id || 0,
  });
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [submitError, setSubmitError] = useState("");
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (categories.length === 0) return;
    setValues((prev) => {
      const exists = categories.some((c) => c.category_id === prev.category_id);
      if (exists) return prev;
      return { ...prev, category_id: categories[0].category_id };
    });
  }, [categories]);

  useEffect(() => {
    if (priorities.length === 0) return;
    setValues((prev) => {
      const exists = priorities.some((p) => p.id === prev.priority_id);
      if (exists) return prev;
      const defaultPriority = priorities.find((p) => p.name === "MEDIUM") || priorities[0];
      return { ...prev, priority_id: defaultPriority.id };
    });
  }, [priorities]);

  const submit = async (event: FormEvent) => {
    event.preventDefault();
    const next: Record<string, string> = {};
    if (values.title.trim().length < 5) next.title = "Use at least 5 characters.";
    if (values.description.trim().length < 15) {
      next.description = "Tell support a little more (15 characters minimum).";
    }
    if (!values.category_id || values.category_id <= 0) {
      next.category_id = "Please select a category.";
    }
    if (!values.priority_id || values.priority_id <= 0) {
      next.priority_id = "Please select a priority.";
    }
    setErrors(next);
    if (Object.keys(next).length) return;

    setSubmitError("");
    setSubmitting(true);
    try {
      await onSave({
        ...values,
        title: values.title.trim(),
        description: values.description.trim(),
        category_id: Number(values.category_id),
        priority_id: Number(values.priority_id),
      });
    } catch (err) {
      setSubmitError(err instanceof Error ? err.message : "Unable to save ticket.");
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <form onSubmit={submit}>
      {(submitError || (categories.length === 0 && apiError)) && (
        <div className="form-alert" role="alert">
          {submitError || apiError}
        </div>
      )}
      <div className="form-group">
        <label htmlFor="ticket-title">Issue title</label>
        <input
          id="ticket-title"
          value={values.title}
          onChange={(e) => setValues({ ...values, title: e.target.value })}
          placeholder="A short summary of the issue"
          autoFocus
        />
        {errors.title && <span className="field-error">{errors.title}</span>}
      </div>
      <div className="form-group">
        <label htmlFor="ticket-description">Description</label>
        <textarea
          id="ticket-description"
          rows={5}
          value={values.description}
          onChange={(e) => setValues({ ...values, description: e.target.value })}
          placeholder="What happened, when it started, and what you already tried"
        />
        {errors.description && <span className="field-error">{errors.description}</span>}
      </div>
      <div className="form-grid">
        <div className="form-group">
          <label htmlFor="ticket-category">Category</label>
          <select
            id="ticket-category"
            value={values.category_id}
            onChange={(e) => setValues({ ...values, category_id: Number(e.target.value) })}
            disabled={categories.length === 0}
          >
            {categories.length === 0 ? (
              <option value={0}>{loading ? "Loading categories..." : "No categories available"}</option>
            ) : (
              categories.map((category) => (
                <option value={category.category_id} key={category.category_id}>
                  {category.name}
                </option>
              ))
            )}
          </select>
          {errors.category_id && <span className="field-error">{errors.category_id}</span>}
          {categories.length === 0 && !loading && (
            <button
              type="button"
              className="text-button"
              onClick={() => refreshData().catch(() => {})}
              style={{ marginTop: "0.35rem" }}
            >
              Reload categories
            </button>
          )}
        </div>
        <div className="form-group">
          <label htmlFor="ticket-priority">Priority</label>
          <select
            id="ticket-priority"
            value={values.priority_id}
            onChange={(e) => setValues({ ...values, priority_id: Number(e.target.value) })}
            disabled={priorities.length === 0}
          >
            {priorities.map((priority) => (
              <option value={priority.id} key={priority.id}>
                {priority.label}
              </option>
            ))}
          </select>
          {errors.priority_id && <span className="field-error">{errors.priority_id}</span>}
        </div>
      </div>
      <div className="modal-actions">
        <button type="button" className="button secondary" onClick={onCancel} disabled={submitting}>
          Cancel
        </button>
        <button
          className="button primary"
          type="submit"
          disabled={submitting || categories.length === 0}
        >
          {submitting ? "Saving..." : ticket ? "Save changes" : "Create ticket"}
        </button>
      </div>
    </form>
  );
}
