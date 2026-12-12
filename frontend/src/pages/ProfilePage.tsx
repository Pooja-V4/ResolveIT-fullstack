import { Building2, Mail, ShieldCheck, UserRound } from "lucide-react";
import PageHeader from "../components/PageHeader";
import { useAuth } from "../contexts/AuthContext";

export default function ProfilePage() {
  const { user } = useAuth();
  if (!user) return null;
  return <>
    <PageHeader eyebrow="Account" title="Profile" description="Your employee identity is provided by the organization." />
    <div className="profile-grid">
      <section className="panel profile-hero"><div className="avatar profile-avatar">{user.name.split(" ").map((v) => v[0]).join("")}</div><h2>{user.name}</h2><p>{user.title}</p><span className="role-badge"><ShieldCheck size={14} />{user.role.replace("_", " ")}</span></section>
      <section className="panel profile-details"><h2>Employee information</h2><div><UserRound size={18} /><span><small>Full name</small><strong>{user.name}</strong></span></div><div><Mail size={18} /><span><small>Work email</small><strong>{user.email}</strong></span></div><div><Building2 size={18} /><span><small>Department</small><strong>{user.department}</strong></span></div><p>Profile fields are read-only in demo mode because employees are pre-existing identity records.</p></section>
    </div>
  </>;
}
