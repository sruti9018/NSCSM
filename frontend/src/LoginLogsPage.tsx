import { useEffect, useMemo, useState } from 'react';
import { Badge } from '../../src/main/resources/templates/ui/primitives/badge';
import { Button } from '../../src/main/resources/templates/ui/primitives/button';

export default function LoginLogsPage() {
  const [logs, setLogs] = useState<any[]>([]);
  const [page, setPage] = useState(1);
  const pageSize = 10;
  useEffect(() => { fetch('/api/login-logs').then(r => r.ok ? r.json() : Promise.reject(r.status)).then(setLogs).catch(() => setLogs([])); }, []);
  useEffect(() => { setPage(1); }, [logs.length]);
  const totalPages = Math.max(1, Math.ceil(logs.length / pageSize));
  const visibleLogs = useMemo(() => logs.slice((page - 1) * pageSize, page * pageSize), [logs, page]);
  return <><div className="mb-8"><div className="mb-2 text-xs font-medium uppercase tracking-widest text-kortix-blue">Security</div><h1 className="text-3xl font-semibold tracking-tight">Account access</h1><p className="mt-2 text-sm text-muted-foreground">Authenticated access events recorded for this workspace.</p></div><section className="overflow-hidden rounded-xl border border-border bg-card divide-y divide-border">{visibleLogs.length ? visibleLogs.map((log, index) => <div key={log.id || index} className="flex items-center justify-between gap-4 p-4"><div><div className="text-sm font-medium">{log.email || log.username || 'Account'}</div><div className="mt-1 text-xs text-muted-foreground">{log.loginTime || '—'} · {log.loginMethod || 'PASSWORD'}</div></div><Badge variant={log.status === 'ACTIVE' ? 'success' : 'secondary'}>{log.status || 'RECORDED'}</Badge></div>) : <div className="p-8 text-sm text-muted-foreground">No account access events yet.</div>}{logs.length > 0 && <div className="flex items-center justify-between gap-3 border-t border-border p-4"><span className="text-xs text-muted-foreground">Page {page} of {totalPages}</span><div className="flex gap-2"><Button size="sm" variant="outline" disabled={page === 1} onClick={() => setPage(value => Math.max(1, value - 1))}>Previous</Button><Button size="sm" variant="outline" disabled={page === totalPages} onClick={() => setPage(value => Math.min(totalPages, value + 1))}>Next</Button></div></div>}</section></>;
}
