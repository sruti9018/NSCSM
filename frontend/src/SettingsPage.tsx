import { useEffect, useState } from 'react';
import { Badge } from '../../src/main/resources/templates/ui/primitives/badge';
import { Input } from '../../src/main/resources/templates/ui/primitives/input';
import { Button } from '../../src/main/resources/templates/ui/primitives/button';

export default function SettingsPage() {
  const [user, setUser] = useState<any>({});
  useEffect(() => { fetch('/api/me').then(r => r.ok ? r.json() : Promise.reject(r.status)).then(setUser).catch(() => undefined); }, []);
  return <><div className="mb-8"><div className="mb-2 text-xs font-medium uppercase tracking-widest text-kortix-blue">Workspace</div><h1 className="text-3xl font-semibold tracking-tight">Settings</h1><p className="mt-2 text-sm text-muted-foreground">Manage your workspace profile and security controls.</p></div><div className="max-w-2xl space-y-4"><section className="rounded-xl border border-border bg-card p-5"><h2 className="font-medium">Profile</h2><div className="mt-5 grid gap-4 sm:grid-cols-2"><label className="space-y-2 text-sm"><span>Full name</span><Input defaultValue={user.fullname || ''} /></label><label className="space-y-2 text-sm"><span>Work email</span><Input defaultValue={user.email || ''} /></label></div><Button variant="blue" size="sm" className="mt-5">Save changes</Button></section><section className="rounded-xl border border-border bg-card p-5"><h2 className="font-medium">Security</h2><div className="mt-4 flex items-center justify-between border-t border-border pt-4"><div><div className="text-sm">Account role</div><div className="text-xs text-muted-foreground">{user.role || '—'}</div></div><Badge variant="secondary">Protected account</Badge></div></section></div></>;
}
