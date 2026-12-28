'use client';

import React, { useState, useEffect, useCallback } from 'react';
import {
  PlusCircle,
  CheckCircle2,
  X,
  AlertCircle,
  Pencil,
  Trash2,
} from 'lucide-react';
import apiClient from '@/lib/api';
import { useRealtimeRefresh } from '@/lib/realtime';
import DataTable, { Column } from '@/components/shared/DataTable';
import ConfirmDialog from '@/components/shared/ConfirmDialog';
import { Department, Faculty } from '@/lib/types';
import { getStoredUser } from '@/lib/auth';

const EMPTY_FORM = {
  firstName: '',
  lastName: '',
  email: '',
  phoneNumber: '',
  designation: 'Professor',
  departmentId: '',
  qualification: '',
  specialization: '',
  status: 'ACTIVE',
};

export default function FacultyDirectoryPage() {
  const [faculty, setFaculty] = useState<Faculty[]>([]);
  const [departments, setDepartments] = useState<Department[]>([]);
  const [loading, setLoading] = useState(true);
  const [modalOpen, setModalOpen] = useState(false);
  const [editingFaculty, setEditingFaculty] = useState<Faculty | null>(null);
  const [deletingFaculty, setDeletingFaculty] = useState<Faculty | null>(null);
  const [form, setForm] = useState(EMPTY_FORM);
  const [submitting, setSubmitting] = useState(false);
  const [msg, setMsg] = useState<{ type: 'success' | 'error'; text: string } | null>(null);
  const [pageFeedback, setPageFeedback] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  const fetchFaculty = useCallback(async () => {
    setLoading(true);
    try {
      const user = getStoredUser();
      const res = await apiClient.get('/api/v1/faculty', {
        params: {
          page: 0,
          size: 100,
          ...(user?.collegeId ? { collegeId: user.collegeId } : {}),
        },
      });
      if (res.data?.data?.content && Array.isArray(res.data.data.content)) {
        setFaculty(res.data.data.content);
      } else if (res.data?.data && Array.isArray(res.data.data)) {
        setFaculty(res.data.data);
      } else {
        setFaculty([]);
      }
    } catch {
      setFaculty([]);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void fetchFaculty();
    const user = getStoredUser();
    apiClient
      .get('/api/v1/departments', {
        params: { page: 0, size: 100, ...(user?.collegeId ? { collegeId: user.collegeId } : {}) },
      })
      .then((res) => {
        const rows = res.data?.data?.content ?? res.data?.data;
        setDepartments(Array.isArray(rows) ? rows : []);
      })
      .catch(() => setDepartments([]));
  }, [fetchFaculty]);

  useRealtimeRefresh(['FACULTY', 'USER', 'DEPARTMENT'], () => {
    void fetchFaculty();
  });

  const openCreateModal = () => {
    setEditingFaculty(null);
    setForm(EMPTY_FORM);
    setMsg(null);
    setModalOpen(true);
  };

  const openEditModal = (row: Faculty) => {
    setEditingFaculty(row);
    setForm({
      firstName: row.firstName || '',
      lastName: row.lastName || '',
      email: row.email || '',
      phoneNumber: row.phoneNumber || '',
      designation: row.designation || 'Professor',
      departmentId: row.departmentId ? String(row.departmentId) : '',
      qualification: row.qualification || '',
      specialization: row.specialization || '',
      status: row.status || 'ACTIVE',
    });
    setMsg(null);
    setModalOpen(true);
  };

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    setMsg(null);

    try {
      const payload = {
        departmentId: Number(form.departmentId),
        firstName: form.firstName.trim(),
        lastName: form.lastName.trim(),
        email: form.email.trim(),
        phoneNumber: form.phoneNumber.trim(),
        designation: form.designation,
        qualification: form.qualification.trim() || undefined,
        specialization: form.specialization.trim() || undefined,
        status: form.status,
      };

      const res = editingFaculty
        ? await apiClient.put(`/api/v1/faculty/${editingFaculty.publicId}`, payload)
        : await apiClient.post('/api/v1/faculty', payload);

      if (!res.data?.success || !res.data?.data) {
        throw new Error(res.data?.message || 'Faculty save failed');
      }

      setPageFeedback({
        type: 'success',
        text: editingFaculty
          ? `Faculty ${form.firstName} updated successfully.`
          : `Faculty ${form.firstName} registered successfully.`,
      });
      setModalOpen(false);
      setEditingFaculty(null);
      setForm(EMPTY_FORM);
      await fetchFaculty();
    } catch (err: any) {
      setMsg({
        type: 'error',
        text: err.response?.data?.message || err.message || 'Failed to save faculty',
      });
    } finally {
      setSubmitting(false);
    }
  };

  const handleDeleteConfirm = async () => {
    if (!deletingFaculty) return;
    const target = deletingFaculty;
    setDeletingFaculty(null);
    setPageFeedback(null);
    try {
      await apiClient.delete(`/api/v1/faculty/${target.publicId}`);
      setPageFeedback({
        type: 'success',
        text: `Faculty "${target.firstName} ${target.lastName || ''}" (${target.employeeId}) removed.`,
      });
      await fetchFaculty();
    } catch (err: any) {
      setPageFeedback({
        type: 'error',
        text: err.response?.data?.message || 'Failed to delete faculty member.',
      });
    }
  };

  const statusBadgeClass = (status: string) => {
    switch ((status || '').toUpperCase()) {
      case 'ACTIVE':
        return 'bg-emerald-50 text-emerald-700 border-emerald-200';
      case 'ON_LEAVE':
        return 'bg-amber-50 text-amber-700 border-amber-200';
      case 'INACTIVE':
      case 'RESIGNED':
        return 'bg-rose-50 text-rose-700 border-rose-200';
      default:
        return 'bg-slate-100 text-slate-700 border-slate-200';
    }
  };

  const columns: Column<Faculty>[] = [
    {
      header: 'Faculty Member',
      accessor: (row) => (
        <div className="flex items-center gap-2.5">
          <div className="w-9 h-9 rounded-xl bg-emerald-50 text-emerald-700 flex items-center justify-center font-bold text-xs">
            {row.firstName?.[0] || 'F'}
          </div>
          <div>
            <div className="font-bold text-slate-900">
              {row.firstName} {row.lastName}
            </div>
            <div className="text-[11px] font-mono text-emerald-700 font-semibold">{row.employeeId}</div>
          </div>
        </div>
      ),
    },
    {
      header: 'Department & Designation',
      accessor: (row) => (
        <div>
          <div className="text-xs font-semibold text-slate-800">{row.designation}</div>
          <div className="text-[11px] text-slate-500">
            {row.departmentName || row.departmentCode || 'Department'}
          </div>
        </div>
      ),
    },
    {
      header: 'Contact Information',
      accessor: (row) => (
        <div>
          <div className="text-xs font-mono text-slate-700">{row.email}</div>
          <div className="text-[11px] text-slate-400">{row.phoneNumber || '—'}</div>
          <div className={`mt-1 text-[10px] font-semibold ${row.userId ? 'text-emerald-700' : 'text-amber-700'}`}>
            {row.userId ? 'Login account linked' : 'No login account linked'}
          </div>
        </div>
      ),
    },
    {
      header: 'Status',
      accessor: (row) => (
        <span
          className={`inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-[10px] font-bold border ${statusBadgeClass(
            row.status
          )}`}
        >
          <span className="w-1.5 h-1.5 rounded-full bg-current"></span>
          {row.status}
        </span>
      ),
    },
  ];

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
        <div>
          <div className="text-xs font-semibold text-emerald-600 uppercase tracking-wider">
            Teaching Personnel
          </div>
          <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight mt-0.5">
            Faculty Directory &amp; Allocations
          </h1>
          <p className="text-xs text-slate-500 mt-1">
            Add, update, and remove academic faculty records, designations, and department assignments.
          </p>
        </div>

        <button
          onClick={openCreateModal}
          className="px-4 py-2 bg-emerald-600 hover:bg-emerald-700 text-white rounded-xl text-xs font-bold shadow-sm shadow-emerald-600/20 flex items-center gap-1.5 transition-all"
        >
          <PlusCircle className="w-4 h-4" />
          <span>Register Faculty</span>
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
          <button
            onClick={() => setPageFeedback(null)}
            className="text-current opacity-70 hover:opacity-100"
          >
            <X className="w-3.5 h-3.5" />
          </button>
        </div>
      )}

      <DataTable
        columns={columns}
        data={faculty}
        loading={loading}
        searchPlaceholder="Filter faculty by name, employee ID, or email..."
        actions={(row) => (
          <>
            <button
              type="button"
              title="Edit faculty"
              onClick={() => openEditModal(row)}
              className="p-1.5 rounded-lg border border-slate-200 text-slate-600 hover:bg-amber-50 hover:text-amber-700 transition-colors"
            >
              <Pencil className="w-3.5 h-3.5" />
            </button>
            <button
              type="button"
              title="Remove faculty"
              onClick={() => setDeletingFaculty(row)}
              className="p-1.5 rounded-lg border border-slate-200 text-slate-600 hover:bg-rose-50 hover:text-rose-700 transition-colors"
            >
              <Trash2 className="w-3.5 h-3.5" />
            </button>
          </>
        )}
      />

      {/* Create / Edit Modal */}
      {modalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/60 backdrop-blur-xs">
          <div className="w-full max-w-md bg-white rounded-2xl shadow-2xl border border-slate-200 overflow-hidden animate-in fade-in zoom-in-95">
            <div className="p-4 border-b border-slate-100 flex items-center justify-between bg-slate-50">
              <h3 className="text-sm font-bold text-slate-900">
                {editingFaculty ? `Edit Faculty (${editingFaculty.employeeId})` : 'Register Faculty Member'}
              </h3>
              <button
                onClick={() => {
                  setModalOpen(false);
                  setEditingFaculty(null);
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

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">First Name</label>
                  <input
                    type="text"
                    required
                    value={form.firstName}
                    onChange={(e) => setForm({ ...form, firstName: e.target.value })}
                    placeholder="Alan"
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Last Name</label>
                  <input
                    type="text"
                    value={form.lastName}
                    onChange={(e) => setForm({ ...form, lastName: e.target.value })}
                    placeholder="Turing"
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                  />
                </div>
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Institutional Email</label>
                <input
                  type="email"
                  required
                  value={form.email}
                  onChange={(e) => setForm({ ...form, email: e.target.value })}
                  placeholder="alan.turing@college.erp"
                  className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800 font-mono"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Department</label>
                <select
                  required
                  value={form.departmentId}
                  onChange={(e) => setForm({ ...form, departmentId: e.target.value })}
                  className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                >
                  <option value="">Select department</option>
                  {departments.map((department) => (
                    <option key={department.id} value={department.id}>
                      {department.code} · {department.name}
                    </option>
                  ))}
                </select>
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Designation</label>
                  <select
                    value={form.designation}
                    onChange={(e) => setForm({ ...form, designation: e.target.value })}
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                  >
                    <option value="Professor">Professor</option>
                    <option value="Associate Professor">Associate Professor</option>
                    <option value="Assistant Professor">Assistant Professor</option>
                    <option value="Head of Department">Head of Department</option>
                    <option value="Lecturer">Lecturer</option>
                  </select>
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Phone Number</label>
                  <input
                    type="text"
                    value={form.phoneNumber}
                    onChange={(e) => setForm({ ...form, phoneNumber: e.target.value })}
                    placeholder="+91-9876543210"
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800 font-mono"
                  />
                </div>
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Qualification</label>
                  <input
                    type="text"
                    value={form.qualification}
                    onChange={(e) => setForm({ ...form, qualification: e.target.value })}
                    placeholder="e.g. Ph.D."
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Specialization</label>
                  <input
                    type="text"
                    value={form.specialization}
                    onChange={(e) => setForm({ ...form, specialization: e.target.value })}
                    placeholder="e.g. AI / ML"
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                  />
                </div>
              </div>

              {editingFaculty && (
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Status</label>
                  <select
                    value={form.status}
                    onChange={(e) => setForm({ ...form, status: e.target.value })}
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                  >
                    <option value="ACTIVE">ACTIVE</option>
                    <option value="ON_LEAVE">ON_LEAVE</option>
                    <option value="INACTIVE">INACTIVE</option>
                    <option value="RESIGNED">RESIGNED</option>
                  </select>
                </div>
              )}

              <div className="pt-2 flex justify-end gap-2 border-t border-slate-100">
                <button
                  type="button"
                  onClick={() => {
                    setModalOpen(false);
                    setEditingFaculty(null);
                  }}
                  className="px-4 py-2 rounded-xl text-xs font-semibold text-slate-600 hover:bg-slate-100"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={submitting}
                  className="px-4 py-2 bg-emerald-600 hover:bg-emerald-700 disabled:opacity-50 text-white rounded-xl text-xs font-bold"
                >
                  {submitting ? 'Saving...' : editingFaculty ? 'Save Changes' : 'Register Faculty'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      <ConfirmDialog
        isOpen={Boolean(deletingFaculty)}
        title="Remove Faculty Member"
        message={`Remove "${deletingFaculty?.firstName || ''} ${deletingFaculty?.lastName || ''}" (${deletingFaculty?.employeeId || ''}) from the faculty directory?`}
        confirmLabel="Remove Faculty"
        isDestructive
        onConfirm={() => void handleDeleteConfirm()}
        onCancel={() => setDeletingFaculty(null)}
      />
    </div>
  );
}
