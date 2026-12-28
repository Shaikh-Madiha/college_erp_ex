'use client';

import React, { useState, useEffect, useCallback } from 'react';
import { PlusCircle, School, X, CheckCircle2, AlertCircle, Pencil, Trash2 } from 'lucide-react';
import apiClient from '@/lib/api';
import DataTable, { Column } from '@/components/shared/DataTable';
import ConfirmDialog from '@/components/shared/ConfirmDialog';
import { getActiveRole, getStoredUser, ROLE_DEPARTMENT_ADMIN } from '@/lib/auth';
import { Section } from '@/lib/types';

interface SemesterOption {
  id: number;
  semesterNumber: number;
  programName?: string;
}

export default function ClassesSectionsPage() {
  const [sections, setSections] = useState<Section[]>([]);
  const [semesters, setSemesters] = useState<SemesterOption[]>([]);
  const [loading, setLoading] = useState(true);
  const [modalOpen, setModalOpen] = useState(false);
  const [editingSection, setEditingSection] = useState<Section | null>(null);
  const [deletingSection, setDeletingSection] = useState<Section | null>(null);
  const [form, setForm] = useState({ name: '', capacity: 60, semesterId: '' as string | number });
  const [submitting, setSubmitting] = useState(false);
  const [msg, setMsg] = useState<{ type: 'success' | 'error'; text: string } | null>(null);
  const [pageFeedback, setPageFeedback] = useState<{ type: 'success' | 'error'; text: string } | null>(null);
  const [departmentAdmin, setDepartmentAdmin] = useState(false);

  useEffect(() => { setDepartmentAdmin(getActiveRole() === ROLE_DEPARTMENT_ADMIN); }, []);

  const loadData = useCallback(async () => {
    if (getActiveRole() === ROLE_DEPARTMENT_ADMIN) {
      setLoading(false);
      return;
    }
    const user = getStoredUser();
    setLoading(true);
    try {
      const [secRes, semRes] = await Promise.all([
        apiClient.get('/api/v1/sections', { params: { size: 100, ...(user?.collegeId ? { collegeId: user.collegeId } : {}) } }).catch(() => null),
        apiClient.get('/api/v1/semesters', { params: { size: 100, ...(user?.collegeId ? { collegeId: user.collegeId } : {}) } }).catch(() => null),
      ]);
      const secList = secRes?.data?.data?.content || secRes?.data?.data || [];
      const semList = semRes?.data?.data?.content || semRes?.data?.data || [];
      setSections(Array.isArray(secList) ? secList : []);
      setSemesters(Array.isArray(semList) ? semList : []);
      if (Array.isArray(semList) && semList.length > 0) {
        setForm((prev) => (prev.semesterId ? prev : { ...prev, semesterId: semList[0].id }));
      }
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadData();
  }, [loadData]);

  const openCreateModal = () => {
    setEditingSection(null);
    setForm({ name: '', capacity: 60, semesterId: semesters[0]?.id || '' });
    setMsg(null);
    setModalOpen(true);
  };

  const openEditModal = (row: Section) => {
    setEditingSection(row);
    setForm({
      name: row.name || '',
      capacity: row.capacity || 60,
      semesterId: row.semesterId || semesters[0]?.id || '',
    });
    setMsg(null);
    setModalOpen(true);
  };

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!form.semesterId) {
      setMsg({ type: 'error', text: 'Select a semester before saving a section.' });
      return;
    }
    setSubmitting(true);
    setMsg(null);

    try {
      const payload = {
        semesterId: Number(form.semesterId),
        name: form.name.trim(),
        capacity: Number(form.capacity),
      };
      if (editingSection?.publicId) {
        await apiClient.put(`/api/v1/sections/${editingSection.publicId}`, payload);
      } else {
        await apiClient.post('/api/v1/sections', payload);
      }
      setPageFeedback({
        type: 'success',
        text: editingSection
          ? `Section "${form.name}" updated successfully.`
          : `Section "${form.name}" created successfully.`,
      });
      setModalOpen(false);
      setEditingSection(null);
      await loadData();
    } catch (err: any) {
      setMsg({ type: 'error', text: err.response?.data?.message || 'Failed to save section' });
    } finally {
      setSubmitting(false);
    }
  };

  const handleDeleteConfirm = async () => {
    if (!deletingSection?.publicId) return;
    const target = deletingSection;
    setDeletingSection(null);
    setPageFeedback(null);
    try {
      await apiClient.delete(`/api/v1/sections/${target.publicId}`);
      setPageFeedback({ type: 'success', text: `Section "${target.name}" removed.` });
      await loadData();
    } catch (err: any) {
      setPageFeedback({ type: 'error', text: err.response?.data?.message || 'Failed to delete section.' });
    }
  };

  const columns: Column<Section>[] = [
    {
      header: 'Section Name & Cohort',
      accessor: (row) => (
        <div className="flex items-center gap-2.5">
          <div className="w-8 h-8 rounded-lg bg-indigo-50 text-indigo-700 flex items-center justify-center font-bold text-xs">
            {row.name.replace('Section ', '')}
          </div>
          <div>
            <div className="font-bold text-slate-900">{row.name}</div>
            <div className="text-[11px] text-slate-500">
              {(row as any).programName || 'Academic Cohort'} · Semester {(row as any).semesterNumber || row.semesterId || '—'}
            </div>
          </div>
        </div>
      ),
    },
    {
      header: 'Assigned Lecture Hall',
      accessor: (row) => (
        <div className="flex items-center gap-1.5 text-xs text-slate-700 font-medium">
          <School className="w-3.5 h-3.5 text-slate-400" />
          <span>{row.roomNumber || 'Assigned per Timetable'}</span>
        </div>
      ),
    },
    {
      header: 'Capacity',
      accessor: (row) => (
        <span className="font-bold text-slate-900 text-xs">
          {row.currentEnrollment ?? 0} / {row.capacity || 60} Seats
        </span>
      ),
    },
    {
      header: 'Status',
      accessor: (row) => (
        <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-[10px] font-bold bg-emerald-50 text-emerald-700 border border-emerald-200">
          <span className="w-1.5 h-1.5 rounded-full bg-emerald-500"></span>
          {row.status || 'ACTIVE'}
        </span>
      ),
    },
  ];

  if (departmentAdmin) {
    return <div role="alert" className="rounded-2xl border border-amber-200 bg-amber-50 p-5 text-sm text-amber-950"><h1 className="font-semibold">Class and section data is unavailable</h1><p className="mt-1 text-amber-900">The current sections API returns college-wide sections and does not apply department scope. This page is hidden until the API enforces the assigned department.</p></div>;
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
        <div>
          <div className="text-xs font-semibold text-indigo-600 uppercase tracking-wider">
            Cohort Structure
          </div>
          <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight mt-0.5">
            Class &amp; Section Management
          </h1>
          <p className="text-xs text-slate-500 mt-1">
            Add, edit, and remove class sections and manage student capacities.
          </p>
        </div>

        <button
          onClick={openCreateModal}
          className="px-4 py-2 bg-indigo-600 hover:bg-indigo-700 text-white rounded-xl text-xs font-bold shadow-sm shadow-indigo-600/20 flex items-center gap-1.5 transition-all"
        >
          <PlusCircle className="w-4 h-4" />
          <span>Add Section</span>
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
        data={sections}
        loading={loading}
        searchPlaceholder="Filter sections by name..."
        actions={(row) => (
          <>
            <button
              type="button"
              title="Edit section"
              onClick={() => openEditModal(row)}
              className="p-1.5 rounded-lg border border-slate-200 text-slate-600 hover:bg-amber-50 hover:text-amber-700 transition-colors"
            >
              <Pencil className="w-3.5 h-3.5" />
            </button>
            <button
              type="button"
              title="Delete section"
              onClick={() => setDeletingSection(row)}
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
                {editingSection ? `Edit Section (${editingSection.name})` : 'Add Class Section'}
              </h3>
              <button
                onClick={() => {
                  setModalOpen(false);
                  setEditingSection(null);
                }}
                className="text-slate-400 hover:text-slate-600"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <form onSubmit={handleSave} className="p-5 space-y-3.5">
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
                <label className="block text-xs font-semibold text-slate-700 mb-1">Academic Semester</label>
                <select
                  required
                  value={form.semesterId}
                  onChange={(e) => setForm({ ...form, semesterId: Number(e.target.value) })}
                  className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                >
                  <option value="">Select semester...</option>
                  {semesters.map((s) => (
                    <option key={s.id} value={s.id}>
                      {s.programName ? `${s.programName} — ` : ''}Semester {s.semesterNumber}
                    </option>
                  ))}
                </select>
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Section Name</label>
                <input
                  type="text"
                  required
                  placeholder="e.g. Section C"
                  value={form.name}
                  onChange={(e) => setForm({ ...form, name: e.target.value })}
                  className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Max Student Capacity</label>
                <input
                  type="number"
                  min={1}
                  required
                  value={form.capacity}
                  onChange={(e) => setForm({ ...form, capacity: Number(e.target.value) })}
                  className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                />
              </div>

              <div className="pt-2 flex justify-end gap-2 border-t border-slate-100">
                <button
                  type="button"
                  onClick={() => {
                    setModalOpen(false);
                    setEditingSection(null);
                  }}
                  className="px-4 py-2 rounded-xl text-xs font-semibold text-slate-600 hover:bg-slate-100"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={submitting}
                  className="px-4 py-2 bg-indigo-600 hover:bg-indigo-700 disabled:opacity-50 text-white rounded-xl text-xs font-bold"
                >
                  {submitting ? 'Saving...' : editingSection ? 'Save Changes' : 'Create Section'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      <ConfirmDialog
        isOpen={Boolean(deletingSection)}
        title="Delete Section"
        message={`Delete section "${deletingSection?.name || ''}"?`}
        confirmLabel="Delete Section"
        isDestructive
        onConfirm={() => void handleDeleteConfirm()}
        onCancel={() => setDeletingSection(null)}
      />
    </div>
  );
}
