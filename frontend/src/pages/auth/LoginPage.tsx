import { ArrowRight, CheckCircle2, Eye, EyeOff, Headphones, LockKeyhole, ShieldCheck, Sparkles, UserRound } from "lucide-react";
import { useState, type FormEvent } from "react";
import { Navigate, useNavigate } from "react-router-dom";
import { APP_MODE } from "../../config";
import { useAuth } from "../../contexts/AuthContext";
import type { Role } from "../../types";

const portals = [
  { role: "EMPLOYEE" as Role, label: "Employee", icon: UserRound, email: "employee@workdesk.com", password: "Employee@123" },
  { role: "SUPPORT_AGENT" as Role, label: "Support agent", icon: Headphones, email: "agent@workdesk.com", password: "Agent@123" },
  { role: "ADMIN" as Role, label: "Administrator", icon: ShieldCheck, email: "admin@workdesk.com", password: "Admin@123" },
];

export default function LoginPage() {
  const { user, login } = useAuth();
  const navigate = useNavigate();
  const [role, setRole] = useState<Role>("EMPLOYEE");
  const current = portals.find((item) => item.role === role)!;
  const [email, setEmail] = useState(current.email);
  const [password, setPassword] = useState(current.password);
  const [showPassword, setShowPassword] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  if (user) return <Navigate to="/dashboard" replace />;
  const selectRole = (nextRole: Role) => {
    const portal = portals.find((item) => item.role === nextRole)!;
    setRole(nextRole); setEmail(portal.email); setPassword(portal.password); setError("");
  };
  const submit = async (event: FormEvent) => {
    event.preventDefault(); setLoading(true); setError("");
    try { await login(email, password, role); navigate("/dashboard"); }
    catch (err) { setError(err instanceof Error ? err.message : "Unable to sign in."); }
    finally { setLoading(false); }
  };
  return (
    <div className="login-page">
      <section className="login-showcase">
        <div className="login-brand"><div className="brand-mark"><span /><span /><span /></div><strong>WORKDESK</strong></div>
        <div className="showcase-copy">
          <span className="showcase-kicker"><Sparkles size={15} /> One place for workplace support</span>
          <h1>Less waiting.<br /><em>More working.</em></h1>
          <p>Report issues, collaborate with your support team, and stay informed from first response to resolution.</p>
          <div className="showcase-points">
            <span><CheckCircle2 size={18} /> Clear ownership and live status</span>
            <span><CheckCircle2 size={18} /> Fast, role-based workflows</span>
            <span><CheckCircle2 size={18} /> A complete audit trail</span>
          </div>
        </div>
        <div className="showcase-card">
          <div className="showcase-card-head"><span className="pulse"><i /></span><div><b>Support is active</b><small>Average first response today</small></div><strong>18m</strong></div>
          <div className="mini-bars"><span style={{ height: "42%" }} /><span style={{ height: "62%" }} /><span style={{ height: "51%" }} /><span style={{ height: "78%" }} /><span style={{ height: "68%" }} /><span style={{ height: "91%" }} /><span style={{ height: "73%" }} /></div>
        </div>
        <small className="login-footer">Internal systems · Secure access · WorkDesk v1.0</small>
      </section>
      <section className="login-panel">
        <div className="login-form-wrap">
          <div className="mobile-login-brand"><div className="brand-mark"><span /><span /><span /></div><strong>WORKDESK</strong></div>
          <span className="eyebrow">Welcome back</span><h2>Sign in to your workspace</h2><p>Select your portal, then use your WorkDesk credentials.</p>
          <div className="portal-tabs" role="tablist">
            {portals.map(({ role: itemRole, label, icon: Icon }) => <button type="button" role="tab" aria-selected={role === itemRole} className={role === itemRole ? "active" : ""} onClick={() => selectRole(itemRole)} key={itemRole}><Icon size={18} /><span>{label}</span></button>)}
          </div>
          <form onSubmit={submit} className="login-form">
            {error && <div className="form-alert" role="alert">{error}</div>}
            <div className="form-group"><label htmlFor="email">Work email</label><input id="email" type="email" value={email} onChange={(e) => setEmail(e.target.value)} autoComplete="username" required /></div>
            <div className="form-group"><div className="label-row"><label htmlFor="password">Password</label><span>Demo credentials prefilled</span></div><div className="password-input"><input id="password" type={showPassword ? "text" : "password"} value={password} onChange={(e) => setPassword(e.target.value)} autoComplete="current-password" required /><button type="button" onClick={() => setShowPassword((value) => !value)} aria-label={showPassword ? "Hide password" : "Show password"}>{showPassword ? <EyeOff size={18} /> : <Eye size={18} />}</button></div></div>
            <button className="button primary login-submit" disabled={loading}>{loading ? <span className="spinner" /> : <><LockKeyhole size={18} /> Sign in as {current.label} <ArrowRight size={18} /></>}</button>
          </form>
          <div className="secure-note"><ShieldCheck size={17} /><span>{APP_MODE === "API" ? "Connected to WorkDesk Spring Boot API." : "This demo stores changes locally in this browser."}</span></div>
        </div>
      </section>
    </div>
  );
}
