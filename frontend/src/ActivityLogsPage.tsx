import { useEffect, useMemo, useState } from 'react';
import { Badge } from '../../src/main/resources/templates/ui/primitives/badge';
import { Button } from '../../src/main/resources/templates/ui/primitives/button';

type Activity = { id: string; kind: string; actor: string; event: string; timestamp: string; ip: string; method: string; status: string };

const asActivity = (kind: string, item: any, index: number): Activity => ({
  id: `${kind}-${item.id ?? index}`,
  kind,
  actor: item.email || item.username || item.actor || 'System',
  event: kind === 'Login' ? (item.status || 'Account access') : (item.action || item.details || item.module || 'Workspace action'),
  timestamp: formatDateTime(item.loginTime || item.timestamp || item.createdAt || item.created_at),
  ip: item.ipAddress || item.ip || '—',
  method: item.loginMethod || (kind === 'Login' ? 'PASSWORD' : '—'),
  status: item.status || 'RECORDED',
});

const formatDateTime = (value: any) => { if (!value) return '—'; const date = new Date(value); return Number.isNaN(date.getTime()) ? String(value) : date.toLocaleString([], { year: 'numeric', month: 'short', day: '2-digit', hour: 'numeric', minute: '2-digit', second: '2-digit', hour12: true }); };

export default function ActivityLogsPage() {
  const [activities, setActivities] = useState<Activity[]>([]);
  const [page, setPage] = useState(1);
  const pageSize = 10;
  useEffect(() => {
    Promise.all([fetch('/api/audit'), fetch('/api/login-logs')])
      .then(async ([audit, login]) => [await audit.json(), await login.json()])
      .then(([audit, login]) => setActivities([
        ...(audit || []).map((item: any, index: number) => asActivity('Audit', item, index)),
        ...(login || []).map((item: any, index: number) => asActivity('Login', item, index)),
      ].sort((a, b) => String(b.timestamp).localeCompare(String(a.timestamp)))))
      .catch(() => setActivities([]));
  }, []);
  const totalPages = Math.max(1, Math.ceil(activities.length / pageSize));
  const visible = useMemo(() => activities.slice((page - 1) * pageSize, page * pageSize), [activities, page]);
  return <>
    <div className="mb-8"><div className="mb-2 text-xs font-medium uppercase tracking-widest text-kortix-blue">Operations</div><h1 className="text-3xl font-semibold tracking-tight">Activity logs</h1><p className="mt-2 text-sm text-muted-foreground">Audit actions and account access with date, time, IP, and authentication method.</p></div>
    <section className="overflow-hidden rounded-xl border border-border bg-card">
      <div className="grid grid-cols-[90px_1fr_160px_150px_120px] gap-3 border-b border-border bg-secondary/40 px-5 py-3 text-[11px] font-medium uppercase tracking-widest text-muted-foreground"><span>Type</span><span>Event</span><span>Account</span><span>Date & time</span><span>IP / method</span></div>
      {visible.length ? <div className="divide-y divide-border">{visible.map(item => <div key={item.id} className="grid grid-cols-[90px_1fr_160px_150px_120px] items-center gap-3 px-5 py-4 text-sm"><Badge variant={item.kind === 'Login' ? 'secondary' : 'outline'}>{item.kind}</Badge><span className="truncate">{item.event}</span><span className="truncate text-muted-foreground">{item.actor}</span><span className="text-xs text-muted-foreground">{item.timestamp}</span><span className="text-xs text-muted-foreground">{item.ip} · {item.method}</span></div>)}</div> : <div className="p-8 text-sm text-muted-foreground">No activity records yet.</div>}
      {activities.length > 0 && <div className="flex items-center justify-between border-t border-border p-4"><span className="text-xs text-muted-foreground">Page {page} of {totalPages}</span><div className="flex gap-2"><Button size="sm" variant="outline" disabled={page === 1} onClick={() => setPage(value => Math.max(1, value - 1))}>Previous</Button><Button size="sm" variant="outline" disabled={page === totalPages} onClick={() => setPage(value => Math.min(totalPages, value + 1))}>Next</Button></div></div>}
    </section>
  </>;
}
