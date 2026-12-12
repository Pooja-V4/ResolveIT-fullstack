import { Edit3, Plus, Tags, Trash2 } from "lucide-react";
import { useState, type FormEvent } from "react";
import ConfirmDialog from "../../components/ConfirmDialog";
import Modal from "../../components/Modal";
import PageHeader from "../../components/PageHeader";
import { useData } from "../../contexts/DataContext";
import type { Category } from "../../types";

export default function CategoriesPage() {
  const data = useData();
  const [editing, setEditing] = useState<Category | null | undefined>(undefined);
  const [deleting, setDeleting] = useState<Category | null>(null);
  return <>
    <PageHeader eyebrow="Administration" title="Ticket categories" description="Keep issue classification clear and useful for reporting." action={<button className="button primary" onClick={() => setEditing(null)}><Plus size={17} /> Add category</button>} />
    <div className="category-grid">{data.categories.map((category, index) => <article className="category-card" key={category.category_id}><div className={`category-icon tone-${index % 4}`}><Tags size={20} /></div><div><span>{data.tickets.filter((t) => t.category_id === category.category_id).length} tickets</span><h2>{category.name}</h2><p>{category.description}</p></div><div><button className="icon-button bordered" onClick={() => setEditing(category)}><Edit3 size={17} /></button><button className="icon-button bordered danger-ghost" disabled={data.tickets.some((t) => t.category_id === category.category_id)} title={data.tickets.some((t) => t.category_id === category.category_id) ? "Category is in use" : "Delete"} onClick={() => setDeleting(category)}><Trash2 size={17} /></button></div></article>)}</div>
    <Modal open={editing !== undefined} title={editing ? "Edit category" : "Add category"} onClose={() => setEditing(undefined)} size="small"><CategoryForm category={editing || undefined} onCancel={() => setEditing(undefined)} onSave={(value) => { data.saveCategory(value); setEditing(undefined); }} /></Modal>
    <ConfirmDialog open={Boolean(deleting)} title="Delete category?" message="This category is not currently used and can be safely removed." confirmLabel="Delete category" danger onClose={() => setDeleting(null)} onConfirm={() => deleting && data.deleteCategory(deleting.category_id)} />
  </>;
}
function CategoryForm({ category, onSave, onCancel }: { category?: Category; onSave: (category: Partial<Category> & Pick<Category, "name" | "description">) => void; onCancel: () => void }) {
  const [name, setName] = useState(category?.name || "");
  const [description, setDescription] = useState(category?.description || "");
  return <form onSubmit={(e: FormEvent) => { e.preventDefault(); onSave({ ...category, name: name.trim(), description: description.trim() }); }}><div className="form-group"><label>Category name</label><input value={name} onChange={(e) => setName(e.target.value)} required autoFocus /></div><div className="form-group"><label>Description</label><textarea rows={4} value={description} onChange={(e) => setDescription(e.target.value)} required /></div><div className="modal-actions"><button type="button" className="button secondary" onClick={onCancel}>Cancel</button><button className="button primary">Save category</button></div></form>;
}
