'use client';

import React, { FormEvent, useCallback, useEffect, useState } from 'react';
import Link from 'next/link';
import { AlertCircle, Building2, CheckCircle2, Plus, X } from 'lucide-react';
import apiClient from '@/lib/api';
import { getStoredUser, ROLE_SUPER_ADMIN } from '@/lib/auth';
import { College } from '@/lib/types';

type InstituteForm = {
  code: string;
  name: string;
  city: string;
  district: string;
  address: string;
  institutionType: string;
  email: string;
  phone: string;
};

const EMPTY_FORM: InstituteForm = {
  code: '', name: '', city: '', district: '', address: '', institutionType: 'PRIVATE', email: '', phone: '',
};

export default function TenantInstitutesPage() {
  const isSuperAdmin = (getStoredUser()?.roles || []).includes(ROLE_SUPER_ADMIN);
  const [institutes, setInstitutes] = useState<College[]>([]);
  const [loading, setLoading] = useState(true);
  const [open, setOpen] = useState(false);
  const [form, setForm] = useState(EMPTY_FORM);
  const [saving, setSaving] = useState(false);
  const [notice, setNotice] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  const loadInstitutes = useCallback(async () => {
    setLoading(true);
    try {
      const response = await apiClient.get('/api/v1/colleges');
      setInstitutes(Array.isArray(response.data?.data) ? response.data.data : []);
    } catch (error: any) {
      setNotice({ type: 'error', text: error.response?.data?.message || 'Could not load institutes.' });
      setInstitutes([]);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { void loadInstitutes(); }, [loadInstitutes]);

  const createInstitute = async (event: FormEvent) => {
    event.preventDefault();
    setSaving(true);
    setNotice(null);
    try {
      const payload = {
        ...form,
        code: form.code.trim().toUpperCase(),
        name: form.name.trim(),
        city: form.city.trim() || undefined,
        district: form.district.trim() || undefined,
        address: form.address.trim() || undefined,
        email: form.email.trim() || undefined,
        phone: form.phone.trim() || undefined,
        status: 'ACTIVE',
      };
      const response = await apiClient.post('/api/v1/colleges', payload);
      if (!response.data?.success) throw new Error(response.data?.message || 'Institute could not be created.');
      setNotice({ type: 'success', text: `Institute “${payload.name}” was added to your tenant.` });
      setForm(EMPTY_FORM);
      setOpen(false);
      await loadInstitutes();
    } catch (error: any) {
      setNotice({ type: 'error', text: error.response?.data?.message || error.message || 'Institute could not be created.' });
    } finally {
      setSaving(false);
    }
  };

  return (
    <main className="max-w-6xl space-y-6">
      <header className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <div className="text-xs font-semibold text-indigo-600 uppercase tracking-wider">Tenant Management</div>
          <h1 className="mt-1 text-2xl font-extrabold text-slate-900">Institutes</h1>
          <p className="mt-1 text-sm text-slate-500">
            {isSuperAdmin
              ? 'Manage institutes across tenants. Active institutes are available during student registration.'
              : 'View institutes assigned to your tenant. New institutes are provisioned by the Platform Super Admin.'}
          </p>
        </div>
        {isSuperAdmin ? (
          <button onClick={() => { setNotice(null); setForm(EMPTY_FORM); setOpen(true); }} className="inline-flex items-center gap-2 rounded-xl bg-indigo-600 px-4 py-2.5 text-sm font-bold text-white hover:bg-indigo-700">
            <Plus className="h-4 w-4" /> Add Institute
          </button>
        ) : (
          <Link href="/admin/departments" className="inline-flex items-center gap-2 rounded-xl bg-emerald-600 px-4 py-2.5 text-sm font-bold text-white hover:bg-emerald-700">
            <Plus className="h-4 w-4" /> Add Department
          </Link>
        )}
      </header>

      {notice && <div className={`flex items-center gap-2 rounded-xl border p-3 text-sm ${notice.type === 'success' ? 'border-emerald-200 bg-emerald-50 text-emerald-800' : 'border-rose-200 bg-rose-50 text-rose-800'}`}>
        {notice.type === 'success' ? <CheckCircle2 className="h-4 w-4" /> : <AlertCircle className="h-4 w-4" />}{notice.text}
      </div>}

      <section className="overflow-hidden rounded-2xl border border-slate-200 bg-white">
        <div className="border-b border-slate-100 px-5 py-4 font-bold text-slate-800">Institutes you can manage</div>
        {loading ? <div className="p-8 text-center text-sm text-slate-500">Loading institutes…</div> : institutes.length === 0 ? <div className="p-8 text-center text-sm text-slate-500">No institutes are linked to this tenant yet.</div> : (
          <div className="divide-y divide-slate-100">
            {institutes.map((institute) => <article key={institute.id} className="flex items-start gap-4 px-5 py-4">
              <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-indigo-50 text-indigo-700"><Building2 className="h-5 w-5" /></div>
              <div className="min-w-0 flex-1">
                <div className="flex flex-wrap items-center gap-2"><h2 className="font-bold text-slate-900">{institute.name}</h2><span className="rounded-md bg-slate-100 px-2 py-0.5 font-mono text-xs text-slate-600">{institute.code}</span><span className={`rounded-full px-2 py-0.5 text-[10px] font-bold ${institute.status === 'ACTIVE' ? 'bg-emerald-50 text-emerald-700' : 'bg-slate-100 text-slate-600'}`}>{institute.status || 'ACTIVE'}</span></div>
                <p className="mt-1 text-sm text-slate-500">{[institute.city, institute.district].filter(Boolean).join(', ') || 'Location not provided'}</p>
                <p className="mt-1 text-xs text-slate-400">{institute.email || 'No email'}{institute.phone ? ` · ${institute.phone}` : ''}</p>
              </div>
            </article>)}
          </div>
        )}
      </section>

      {open && <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/50 p-4">
        <form onSubmit={createInstitute} className="w-full max-w-2xl space-y-4 rounded-2xl bg-white p-5 shadow-2xl">
          <div className="flex items-center justify-between"><h2 className="text-lg font-bold text-slate-900">Add institute</h2><button type="button" onClick={() => setOpen(false)} aria-label="Close"><X className="h-5 w-5 text-slate-500" /></button></div>
          <div className="grid gap-3 sm:grid-cols-2">
            <label className="text-xs font-semibold text-slate-700">Institute name<input required maxLength={255} value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} className="mt-1 w-full rounded-lg border border-slate-200 px-3 py-2 text-sm" /></label>
            <label className="text-xs font-semibold text-slate-700">Institute code<input required maxLength={50} value={form.code} onChange={(e) => setForm({ ...form, code: e.target.value })} className="mt-1 w-full rounded-lg border border-slate-200 px-3 py-2 text-sm uppercase" /></label>
            <label className="text-xs font-semibold text-slate-700">Type<select value={form.institutionType} onChange={(e) => setForm({ ...form, institutionType: e.target.value })} className="mt-1 w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"><option value="GOVERNMENT">Government</option><option value="PRIVATE">Private</option><option value="CONSTITUENT">Constituent</option><option value="GRANT_IN_AID">Grant-in-aid</option></select></label>
            <label className="text-xs font-semibold text-slate-700">City<input value={form.city} onChange={(e) => setForm({ ...form, city: e.target.value })} className="mt-1 w-full rounded-lg border border-slate-200 px-3 py-2 text-sm" /></label>
            <label className="text-xs font-semibold text-slate-700">District<input value={form.district} onChange={(e) => setForm({ ...form, district: e.target.value })} className="mt-1 w-full rounded-lg border border-slate-200 px-3 py-2 text-sm" /></label>
            <label className="text-xs font-semibold text-slate-700">Email<input type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} className="mt-1 w-full rounded-lg border border-slate-200 px-3 py-2 text-sm" /></label>
            <label className="text-xs font-semibold text-slate-700">Phone<input value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} className="mt-1 w-full rounded-lg border border-slate-200 px-3 py-2 text-sm" /></label>
            <label className="text-xs font-semibold text-slate-700 sm:col-span-2">Address<textarea rows={2} value={form.address} onChange={(e) => setForm({ ...form, address: e.target.value })} className="mt-1 w-full rounded-lg border border-slate-200 px-3 py-2 text-sm" /></label>
          </div>
          <p className="text-xs text-slate-500">This institute will be created inside your current tenant. Its active record will appear in the student registration institute list.</p>
          <div className="flex justify-end gap-2 border-t border-slate-100 pt-3"><button type="button" onClick={() => setOpen(false)} className="rounded-lg px-4 py-2 text-sm font-semibold text-slate-600 hover:bg-slate-100">Cancel</button><button disabled={saving} className="rounded-lg bg-indigo-600 px-4 py-2 text-sm font-bold text-white disabled:opacity-50">{saving ? 'Adding…' : 'Add Institute'}</button></div>
        </form>
      </div>}
    </main>
  );
}
