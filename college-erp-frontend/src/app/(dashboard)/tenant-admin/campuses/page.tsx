'use client';

import React, { useState, useEffect, useCallback } from 'react';
import { School, MapPin, PlusCircle, X, CheckCircle2, AlertCircle, Pencil, Trash2 } from 'lucide-react';
import apiClient from '@/lib/api';
import DataTable, { Column } from '@/components/shared/DataTable';
import ConfirmDialog from '@/components/shared/ConfirmDialog';
import { getStoredUser } from '@/lib/auth';

interface CampusItem {
  id: number;
  publicId: string;
  collegeId: number;
  name: string;
  location?: string;
  status?: string;
}

export default function CampusesPage() {
  const [campuses, setCampuses] = useState<CampusItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [modalOpen, setModalOpen] = useState(false);
  const [editingCampus, setEditingCampus] = useState<CampusItem | null>(null);
  const [deletingCampus, setDeletingCampus] = useState<CampusItem | null>(null);
  const [form, setForm] = useState({ name: '', location: '' });
  const [submitting, setSubmitting] = useState(false);
  const [msg, setMsg] = useState<{ type: 'success' | 'error'; text: string } | null>(null);
  const [pageFeedback, setPageFeedback] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  const loadCampuses = useCallback(async () => {
    const user = getStoredUser();
    setLoading(true);
    try {
      const res = await apiClient.get('/api/v1/campuses', {
        params: user?.collegeId ? { collegeId: user.collegeId } : {},
      });
      if (Array.isArray(res.data?.data)) {
        setCampuses(res.data.data);
      } else {
        setCampuses([]);
      }
    } catch {
      setCampuses([]);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadCampuses();
  }, [loadCampuses]);

  const openCreateModal = () => {
    setEditingCampus(null);
    setForm({ name: '', location: '' });
    setMsg(null);
    setModalOpen(true);
  };

  const openEditModal = (row: CampusItem) => {
    setEditingCampus(row);
    setForm({ name: row.name || '', location: row.location || '' });
    setMsg(null);
    setModalOpen(true);
  };

  const handleSaveCampus = async (e: React.FormEvent) => {
    e.preventDefault();
    const user = getStoredUser();
    const collegeId = editingCampus?.collegeId || user?.collegeId;
    if (!collegeId) {
      setMsg({ type: 'error', text: 'College scope is required to save a campus.' });
      return;
    }
    setSubmitting(true);
    setMsg(null);
    try {
      const payload = {
        collegeId,
        name: form.name.trim(),
        location: form.location.trim(),
      };
      if (editingCampus) {
        await apiClient.put(`/api/v1/campuses/${editingCampus.publicId}`, payload);
      } else {
        await apiClient.post('/api/v1/campuses', payload);
      }
      setPageFeedback({
        type: 'success',
        text: editingCampus
          ? `Campus "${form.name}" updated successfully.`
          : `Campus "${form.name}" created successfully.`,
      });
      setModalOpen(false);
      setEditingCampus(null);
      setForm({ name: '', location: '' });
      await loadCampuses();
    } catch (err: any) {
      setMsg({ type: 'error', text: err.response?.data?.message || 'Failed to save campus location' });
    } finally {
      setSubmitting(false);
    }
  };

  const handleDeleteConfirm = async () => {
    if (!deletingCampus) return;
    const target = deletingCampus;
    setDeletingCampus(null);
    setPageFeedback(null);
    try {
      await apiClient.delete(`/api/v1/campuses/${target.publicId}`);
      setPageFeedback({ type: 'success', text: `Campus "${target.name}" removed.` });
      await loadCampuses();
    } catch (err: any) {
      setPageFeedback({ type: 'error', text: err.response?.data?.message || 'Failed to delete campus.' });
    }
  };

  const columns: Column<CampusItem>[] = [
    {
      header: 'Campus Name',
      accessor: (row) => (
        <div className="flex items-center gap-2.5">
          <div className="w-8 h-8 rounded-lg bg-cyan-50 text-cyan-700 flex items-center justify-center font-bold text-xs">
            <School className="w-4 h-4" />
          </div>
          <div>
            <div className="font-bold text-slate-900">{row.name}</div>
            <div className="text-[11px] font-mono text-cyan-700 font-semibold">ID #{row.id}</div>
          </div>
        </div>
      ),
    },
    {
      header: 'Location / Address',
      accessor: (row) => (
        <div className="flex items-center gap-1.5 text-xs text-slate-600">
          <MapPin className="w-3.5 h-3.5 text-slate-400" />
          <span>{row.location || 'Main Institutional Campus'}</span>
        </div>
      ),
    },
    {
      header: 'Operational Status',
      accessor: (row) => (
        <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-[10px] font-bold bg-emerald-50 text-emerald-700 border border-emerald-200">
          <span className="w-1.5 h-1.5 rounded-full bg-emerald-500"></span>
          {row.status || 'ACTIVE'}
        </span>
      ),
    },
  ];

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
        <div>
          <div className="text-xs font-semibold text-cyan-600 uppercase tracking-wider">
            Physical Infrastructure
          </div>
          <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight mt-0.5">
            Campus Facilities &amp; Real Estate
          </h1>
          <p className="text-xs text-slate-500 mt-1">
            Add, update, and remove institutional campus locations and addresses.
          </p>
        </div>

        <button
          onClick={openCreateModal}
          className="px-4 py-2 bg-cyan-600 hover:bg-cyan-700 text-white rounded-xl text-xs font-bold shadow-sm shadow-cyan-600/20 flex items-center gap-1.5 transition-all"
        >
          <PlusCircle className="w-4 h-4" />
          <span>Add Campus Location</span>
        </button>
      </div>

      {pageFeedback && (
        <div
          className={`p-3 rounded-xl text-xs flex items-center justify-between border ${
            pageFeedback.type === 'success'
              ? 'bg-emerald-50 text-emerald-800 border-emerald-200'
              : 'bg-rose-50 text-rose-800 border-rose-200'
          }`}
        >
          <div className="flex items-center gap-2">
            {pageFeedback.type === 'success' ? (
              <CheckCircle2 className="w-4 h-4 text-emerald-600" />
            ) : (
              <AlertCircle className="w-4 h-4 text-rose-600" />
            )}
            <span>{pageFeedback.text}</span>
          </div>
          <button onClick={() => setPageFeedback(null)} className="opacity-70 hover:opacity-100">
            <X className="w-3.5 h-3.5" />
          </button>
        </div>
      )}

      <DataTable
        columns={columns}
        data={campuses}
        loading={loading}
        searchPlaceholder="Filter campuses by name or location..."
        actions={(row) => (
          <>
            <button
              type="button"
              title="Edit campus"
              onClick={() => openEditModal(row)}
              className="p-1.5 rounded-lg border border-slate-200 text-slate-600 hover:bg-amber-50 hover:text-amber-700 transition-colors"
            >
              <Pencil className="w-3.5 h-3.5" />
            </button>
            <button
              type="button"
              title="Delete campus"
              onClick={() => setDeletingCampus(row)}
              className="p-1.5 rounded-lg border border-slate-200 text-slate-600 hover:bg-rose-50 hover:text-rose-700 transition-colors"
            >
              <Trash2 className="w-3.5 h-3.5" />
            </button>
          </>
        )}
      />

      {modalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/60 backdrop-blur-xs">
          <div className="w-full max-w-md bg-white rounded-2xl shadow-2xl border border-slate-200 overflow-hidden">
            <div className="p-4 border-b border-slate-100 flex items-center justify-between bg-slate-50">
              <h3 className="text-sm font-bold text-slate-900">
                {editingCampus ? 'Edit Campus Location' : 'Add Campus Location'}
              </h3>
              <button
                onClick={() => {
                  setModalOpen(false);
                  setEditingCampus(null);
                }}
                className="text-slate-400 hover:text-slate-600"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <form onSubmit={handleSaveCampus} className="p-5 space-y-3.5">
              {msg && (
                <div
                  className={`p-2.5 rounded-xl text-xs flex items-center gap-2 ${
                    msg.type === 'success' ? 'bg-emerald-50 text-emerald-800' : 'bg-rose-50 text-rose-800'
                  }`}
                >
                  {msg.type === 'success' ? <CheckCircle2 className="w-4 h-4" /> : <AlertCircle className="w-4 h-4" />}
                  <span>{msg.text}</span>
                </div>
              )}

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Campus Name</label>
                <input
                  type="text"
                  required
                  placeholder="e.g. North Innovation Campus"
                  value={form.name}
                  onChange={(e) => setForm({ ...form, name: e.target.value })}
                  className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Address / Location</label>
                <input
                  type="text"
                  required
                  placeholder="e.g. Tech City Corridor, Bengaluru"
                  value={form.location}
                  onChange={(e) => setForm({ ...form, location: e.target.value })}
                  className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                />
              </div>

              <div className="pt-2 flex justify-end gap-2 border-t border-slate-100">
                <button
                  type="button"
                  onClick={() => {
                    setModalOpen(false);
                    setEditingCampus(null);
                  }}
                  className="px-4 py-2 rounded-xl text-xs font-semibold text-slate-600 hover:bg-slate-100"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={submitting}
                  className="px-4 py-2 bg-cyan-600 hover:bg-cyan-700 disabled:opacity-50 text-white rounded-xl text-xs font-bold"
                >
                  {submitting ? 'Saving...' : editingCampus ? 'Save Changes' : 'Create Campus'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      <ConfirmDialog
        isOpen={Boolean(deletingCampus)}
        title="Delete Campus"
        message={`Delete campus "${deletingCampus?.name || ''}"?`}
        confirmLabel="Delete Campus"
        isDestructive
        onConfirm={() => void handleDeleteConfirm()}
        onCancel={() => setDeletingCampus(null)}
      />
    </div>
  );
}
