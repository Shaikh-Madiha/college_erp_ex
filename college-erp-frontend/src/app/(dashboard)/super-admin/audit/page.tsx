'use client';

import React, { useState, useEffect } from 'react';
import { Activity, ShieldCheck } from 'lucide-react';
import apiClient from '@/lib/api';
import DataTable, { Column } from '@/components/shared/DataTable';

interface AuditLogItem {
  id: number;
  attemptedAt: string;
  usernameAttempted: string;
  userAgent?: string;
  ipAddress: string;
  status: string;
}

export default function AuditLogsPage() {
  const [logs, setLogs] = useState<AuditLogItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    apiClient
      .get('/api/v1/auth/login-history')
      .then((res) => {
        if (Array.isArray(res.data?.data)) {
          setLogs(res.data.data);
        } else {
          setError('Sign-in history could not be read. Please refresh and try again.');
        }
      })
      .catch((err) => setError(err?.response?.data?.message || 'Sign-in history could not be loaded. Please refresh and try again.'))
      .finally(() => setLoading(false));
  }, []);

  const columns: Column<AuditLogItem>[] = [
    {
      header: 'Timestamp',
      accessor: (row) => (
        <span className="font-mono text-slate-500 text-[11px] whitespace-nowrap">
          {new Date(row.attemptedAt).toLocaleString()}
        </span>
      ),
    },
    {
      header: 'Username / Email Attempted',
      accessor: (row) => (
        <div className="font-bold text-slate-900">{row.usernameAttempted}</div>
      ),
    },
    {
      header: 'User Agent',
      accessor: (row) => (
        <span className="text-slate-600 text-xs line-clamp-1">{row.userAgent || 'Unknown'}</span>
      ),
    },
    {
      header: 'Source IP',
      accessor: (row) => (
        <span className="font-mono text-[11px] text-slate-500">{row.ipAddress || '—'}</span>
      ),
    },
    {
      header: 'Outcome',
      accessor: (row) => (
        <span
          className={`inline-flex items-center gap-1 px-2 py-0.5 rounded-full text-[10px] font-bold border ${
            row.status === 'SUCCESS'
              ? 'bg-emerald-50 text-emerald-700 border-emerald-200'
              : 'bg-rose-50 text-rose-700 border-rose-200'
          }`}
        >
          <span className={`w-1.5 h-1.5 rounded-full ${row.status === 'SUCCESS' ? 'bg-emerald-500' : 'bg-rose-500'}`}></span>
          {row.status}
        </span>
      ),
    },
  ];

  return (
    <div className="space-y-6">
      <div>
        <div className="text-xs font-semibold text-purple-600 uppercase tracking-wider">
          Security & Compliance
        </div>
        <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight mt-0.5">
          Sign-in history
        </h1>
        <p className="text-xs text-slate-500 mt-1">
          Recent sign-in activity for platform accounts.
        </p>
      </div>

      {error && <div role="alert" className="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-800">{error}</div>}

      <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
        <div className="p-4 bg-white rounded-2xl border border-slate-200/80 shadow-xs flex items-center gap-3">
          <div className="w-10 h-10 rounded-xl bg-sky-50 text-sky-600 flex items-center justify-center font-bold">
            <Activity className="w-5 h-5" />
          </div>
          <div>
            <div className="text-xs text-slate-500 font-medium">Sign-in records shown</div>
            <div className="text-sm font-bold text-slate-900">{logs.length}</div>
          </div>
        </div>
        <div className="p-4 bg-white rounded-2xl border border-slate-200/80 shadow-xs flex items-center gap-3">
          <div className="w-10 h-10 rounded-xl bg-emerald-50 text-emerald-600 flex items-center justify-center font-bold"><ShieldCheck className="w-5 h-5" /></div>
          <div><div className="text-xs text-slate-500 font-medium">History type</div><div className="text-sm font-bold text-slate-900">Account sign-ins</div></div>
        </div>
      </div>

      <DataTable
        columns={columns}
        data={logs}
        loading={loading}
        searchPlaceholder="Filter audit records by username, IP, or status..."
        emptyMessage="No login or authentication events recorded yet."
      />
    </div>
  );
}
