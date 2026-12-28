'use client';

import React, { useState, useEffect, useCallback } from 'react';
import { Bell, Pin, PlusCircle, Trash2, X, CheckCircle2, AlertCircle } from 'lucide-react';
import apiClient from '@/lib/api';
import { getStoredUser, getActiveRole, ROLE_SUPER_ADMIN, ROLE_TENANT_ADMIN, ROLE_ADMIN, ROLE_FACULTY } from '@/lib/auth';

interface NoticeItem {
  id: number;
  publicId: string;
  collegeId: number;
  collegeName: string;
  title: string;
  content: string;
  category: string;
  targetRole: string;
  pinned: boolean;
  publishedAt: string;
  createdBy?: string;
}

export default function NoticesBoardPage() {
  const [notices, setNotices] = useState<NoticeItem[]>([]);
  const [categoryFilter, setCategoryFilter] = useState('');
  const [loading, setLoading] = useState(true);
  const [canPublish, setCanPublish] = useState(false);
  const [canPin, setCanPin] = useState(false);
  const [modalOpen, setModalOpen] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [msg, setMsg] = useState<{ type: 'success' | 'error'; text: string } | null>(null);
  const [form, setForm] = useState({
    title: '',
    content: '',
    category: 'GENERAL',
    targetRole: 'ALL',
    pinned: false,
  });

  const loadNotices = useCallback(async () => {
    const user = getStoredUser();
    setLoading(true);
    try {
      const res = await apiClient.get('/api/v1/notices', {
        params: {
          size: 50,
          ...(user?.collegeId ? { collegeId: user.collegeId } : {}),
          ...(categoryFilter ? { category: categoryFilter } : {}),
        },
      });
      const list = res.data?.data?.content || res.data?.data || [];
      setNotices(Array.isArray(list) ? list : []);
    } catch {
      setNotices([]);
    } finally {
      setLoading(false);
    }
  }, [categoryFilter]);

  useEffect(() => {
    const role = getActiveRole();
    setCanPublish([ROLE_SUPER_ADMIN, ROLE_TENANT_ADMIN, ROLE_ADMIN, ROLE_FACULTY].includes(role));
    setCanPin([ROLE_SUPER_ADMIN, ROLE_TENANT_ADMIN, ROLE_ADMIN].includes(role));
    void loadNotices();
  }, [loadNotices]);

  const handlePublish = async (e: React.FormEvent) => {
    e.preventDefault();
    const user = getStoredUser();
    setSubmitting(true);
    setMsg(null);
    try {
      await apiClient.post('/api/v1/notices', {
        collegeId: user?.collegeId,
        title: form.title.trim(),
        content: form.content.trim(),
        category: form.category,
        targetRole: form.targetRole,
        pinned: form.pinned,
      });
      setMsg({ type: 'success', text: 'Notice published successfully!' });
      await loadNotices();
      setTimeout(() => {
        setModalOpen(false);
        setForm({ title: '', content: '', category: 'GENERAL', targetRole: 'ALL', pinned: false });
      }, 600);
    } catch (err: any) {
      setMsg({ type: 'error', text: err.response?.data?.message || 'Failed to publish notice' });
    } finally {
      setSubmitting(false);
    }
  };

  const handleTogglePin = async (publicId: string) => {
    try {
      await apiClient.patch(`/api/v1/notices/${publicId}/pin`);
      await loadNotices();
    } catch {
      // ignore
    }
  };

  const handleDelete = async (publicId: string) => {
    try {
      await apiClient.delete(`/api/v1/notices/${publicId}`);
      await loadNotices();
    } catch {
      // ignore
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <div className="text-xs font-semibold text-indigo-600 uppercase tracking-wider">
            Institutional Communications
          </div>
          <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight mt-0.5">
            Notices, Circulars &amp; Advisories
          </h1>
          <p className="text-xs text-slate-500 mt-1">
            Official college-wide announcements, exam notices, fee circulars, and automated attendance alerts.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <select
            value={categoryFilter}
            onChange={(e) => setCategoryFilter(e.target.value)}
            className="px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs font-semibold text-slate-700"
          >
            <option value="">All Categories</option>
            <option value="GENERAL">General</option>
            <option value="ACADEMIC">Academic</option>
            <option value="EXAM">Examinations</option>
            <option value="FEES">Fees &amp; Billing</option>
            <option value="ATTENDANCE">Attendance</option>
            <option value="URGENT">Urgent</option>
          </select>

          {canPublish && (
            <button
              onClick={() => {
                setModalOpen(true);
                setMsg(null);
              }}
              className="px-4 py-2 bg-indigo-600 hover:bg-indigo-700 text-white rounded-xl text-xs font-bold flex items-center gap-1.5"
            >
              <PlusCircle className="w-4 h-4" />
              <span>Publish Notice</span>
            </button>
          )}
        </div>
      </div>

      {loading ? (
        <div className="p-10 text-center bg-white rounded-2xl border border-slate-200 text-xs text-slate-500">
          Loading notices...
        </div>
      ) : notices.length === 0 ? (
        <div className="p-10 text-center bg-white rounded-2xl border border-slate-200 text-xs text-slate-500">
          <Bell className="w-8 h-8 text-slate-300 mx-auto mb-2" />
          No active notices published for this category yet.
        </div>
      ) : (
        <div className="space-y-3">
          {notices.map((n) => (
            <div
              key={n.publicId}
              className={`bg-white rounded-2xl border p-5 shadow-xs ${
                n.pinned ? 'border-amber-300 bg-amber-50/20' : 'border-slate-200/80'
              }`}
            >
              <div className="flex flex-col sm:flex-row sm:items-start justify-between gap-3">
                <div className="space-y-1.5">
                  <div className="flex flex-wrap items-center gap-2">
                    {n.pinned && (
                      <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-full bg-amber-100 text-amber-800 text-[10px] font-bold">
                        <Pin className="w-3 h-3" />
                        PINNED
                      </span>
                    )}
                    <span className="px-2 py-0.5 rounded-full bg-indigo-50 text-indigo-700 border border-indigo-200 text-[10px] font-bold">
                      {n.category}
                    </span>
                    <span className="px-2 py-0.5 rounded-full bg-slate-100 text-slate-600 text-[10px] font-mono">
                      Audience: {n.targetRole}
                    </span>
                    <span className="text-[11px] text-slate-400 font-mono">
                      {new Date(n.publishedAt).toLocaleString()}
                    </span>
                  </div>
                  <h2 className="text-base font-bold text-slate-900">{n.title}</h2>
                  <p className="text-xs text-slate-600 leading-relaxed whitespace-pre-wrap">{n.content}</p>
                </div>

                {(canPin || canPublish) && (
                  <div className="flex items-center gap-1.5 flex-shrink-0">
                    {canPin && (
                      <button
                        onClick={() => void handleTogglePin(n.publicId)}
                        className="p-2 rounded-lg border border-slate-200 hover:bg-amber-50 text-slate-600 hover:text-amber-700"
                        title={n.pinned ? 'Unpin notice' : 'Pin notice'}
                      >
                        <Pin className="w-3.5 h-3.5" />
                      </button>
                    )}
                    {canPublish && (
                      <button
                        onClick={() => void handleDelete(n.publicId)}
                        className="p-2 rounded-lg border border-slate-200 hover:bg-rose-50 text-slate-600 hover:text-rose-700"
                        title="Delete notice"
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    )}
                  </div>
                )}
              </div>
            </div>
          ))}
        </div>
      )}

      {modalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/60 backdrop-blur-xs">
          <div className="w-full max-w-lg bg-white rounded-2xl shadow-2xl border border-slate-200 overflow-hidden">
            <div className="p-4 border-b border-slate-100 flex items-center justify-between bg-slate-50">
              <h3 className="text-sm font-bold text-slate-900">Publish Institutional Notice</h3>
              <button onClick={() => setModalOpen(false)} className="text-slate-400 hover:text-slate-600">
                <X className="w-4 h-4" />
              </button>
            </div>

            <form onSubmit={handlePublish} className="p-5 space-y-3.5">
              {msg && (
                <div className={`p-2.5 rounded-xl text-xs flex items-center gap-2 ${msg.type === 'success' ? 'bg-emerald-50 text-emerald-800' : 'bg-rose-50 text-rose-800'}`}>
                  {msg.type === 'success' ? <CheckCircle2 className="w-4 h-4" /> : <AlertCircle className="w-4 h-4" />}
                  <span>{msg.text}</span>
                </div>
              )}

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Notice Title</label>
                <input
                  type="text"
                  required
                  value={form.title}
                  onChange={(e) => setForm({ ...form, title: e.target.value })}
                  placeholder="e.g. Mid-Semester Examination Schedule Released"
                  className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                />
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Category</label>
                  <select
                    value={form.category}
                    onChange={(e) => setForm({ ...form, category: e.target.value })}
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                  >
                    <option value="GENERAL">General</option>
                    <option value="ACADEMIC">Academic</option>
                    <option value="EXAM">Examinations</option>
                    <option value="FEES">Fees &amp; Billing</option>
                    <option value="ATTENDANCE">Attendance</option>
                    <option value="URGENT">Urgent</option>
                  </select>
                </div>

                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Target Audience</label>
                  <select
                    value={form.targetRole}
                    onChange={(e) => setForm({ ...form, targetRole: e.target.value })}
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                  >
                    <option value="ALL">All Campus Members</option>
                    <option value="STUDENT">Students Only</option>
                    <option value="FACULTY">Faculty Only</option>
                    <option value="ADMIN">Administrators Only</option>
                  </select>
                </div>
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Circular Details</label>
                <textarea
                  rows={4}
                  required
                  value={form.content}
                  onChange={(e) => setForm({ ...form, content: e.target.value })}
                  placeholder="Write the full circular or announcement..."
                  className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                />
              </div>

              {canPin && (
                <label className="flex items-center gap-2 text-xs text-slate-700 font-medium cursor-pointer">
                  <input
                    type="checkbox"
                    checked={form.pinned}
                    onChange={(e) => setForm({ ...form, pinned: e.target.checked })}
                    className="rounded border-slate-300 text-indigo-600"
                  />
                  <span>Pin this notice to the top of the board</span>
                </label>
              )}

              <div className="pt-2 flex justify-end gap-2 border-t border-slate-100">
                <button type="button" onClick={() => setModalOpen(false)} className="px-4 py-2 rounded-xl text-xs font-semibold text-slate-600 hover:bg-slate-100">
                  Cancel
                </button>
                <button type="submit" disabled={submitting} className="px-4 py-2 bg-indigo-600 hover:bg-indigo-700 text-white rounded-xl text-xs font-bold">
                  {submitting ? 'Publishing...' : 'Publish Notice'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
