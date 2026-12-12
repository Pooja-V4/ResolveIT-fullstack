import { Database, Moon, RotateCcw, Sun } from "lucide-react";
import { useState } from "react";
import ConfirmDialog from "../components/ConfirmDialog";
import PageHeader from "../components/PageHeader";
import { APP_MODE } from "../config";
import { useData } from "../contexts/DataContext";
import { useTheme } from "../contexts/ThemeContext";

export default function SettingsPage() {
  const { theme, setTheme } = useTheme();
  const { resetDemo } = useData();
  const [resetOpen, setResetOpen] = useState(false);
  return <>
    <PageHeader eyebrow="Preferences" title="Settings" description="Personalize your WorkDesk experience and review environment status." />
    <div className="settings-stack">
      <section className="panel setting-card"><div><h2>Appearance</h2><p>Choose how WorkDesk looks on this device.</p></div><div className="theme-options"><button className={theme === "light" ? "active" : ""} onClick={() => setTheme("light")}><Sun size={19} /><span><strong>Light</strong><small>Bright and focused</small></span></button><button className={theme === "dark" ? "active" : ""} onClick={() => setTheme("dark")}><Moon size={19} /><span><strong>Dark</strong><small>Comfortable in low light</small></span></button></div></section>
      <section className="panel setting-card"><div><h2>Data environment</h2><p>Demo and API data are never silently mixed.</p></div><div className="environment-card"><Database size={20} /><span><strong>{APP_MODE} mode</strong><small>{APP_MODE === "DEMO" ? "Changes persist in localStorage on this browser." : "Connected to the Spring Boot + PostgreSQL API."}</small></span><i /></div></section>
      {APP_MODE === "DEMO" && <section className="panel setting-card danger-setting"><div><h2>Reset demo workspace</h2><p>Restore all tickets, history, people, categories, and notifications.</p></div><button className="button danger-outline" onClick={() => setResetOpen(true)}><RotateCcw size={17} /> Reset demo data</button></section>}
    </div>
    <ConfirmDialog open={resetOpen} title="Reset demo workspace?" message="All local changes will be replaced with the original sample data." confirmLabel="Reset workspace" danger onClose={() => setResetOpen(false)} onConfirm={resetDemo} />
  </>;
}
