'use client';

import React, { useState, useEffect, useCallback } from 'react';
import {
  PlusCircle,
  UserCheck,
  X,
  CheckCircle2,
  AlertCircle,
  Pencil,
  Trash2,
} from 'lucide-react';
import apiClient from '@/lib/api';
import DataTable, { Column } from '@/components/shared/DataTable';
import ConfirmDialog from '@/components/shared/ConfirmDialog';
import { College, Department, Faculty, Program } from '@/lib/types';
import { getStoredUser } from '@/lib/auth';

const EMPTY_FORM = {
  collegeId: '',
  code: '',
  name: '',
  hodUserId: '',
};

export default function DepartmentsPage() {
  const roles = getStoredUser()?.roles ?? [];
  const canManageDepartments = roles.includes('ROLE_SUPER_ADMIN') || roles.includes('ROLE_TENANT_ADMIN');
  const [departments, setDepartments] = useState<Department[]>([]);
  const [colleges, setColleges] = useState<College[]>([]);
  const [selectedCollegeFilter, setSelectedCollegeFilter] = useState<string>(canManageDepartments ? 'ALL' : '');
  const [facultyUsers, setFacultyUsers] = useState<Faculty[]>([]);
  const [programs, setPrograms] = useState<Program[]>([]);
  const [loading, setLoading] = useState(true);
  const [modalOpen, setModalOpen] = useState(false);
  const [editingDept, setEditingDept] = useState<Department | null>(null);
  const [deletingDept, setDeletingDept] = useState<Department | null>(null);
  const [form, setForm] = useState(EMPTY_FORM);
  const [submitting, setSubmitting] = useState(false);
  const [msg, setMsg] = useState<{ type: 'success' | 'error'; text: string } | null>(null);
  const [pageFeedback, setPageFeedback] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  const fetchData = useCallback(async () => {
    setLoading(true);
    try {
      const user = getStoredUser();
      const showAll = canManageDepartments && selectedCollegeFilter === 'ALL';
      const activeCollegeParam =
        !showAll && selectedCollegeFilter && selectedCollegeFilter !== 'ALL'
          ? { collegeId: Number(selectedCollegeFilter) }
          : !showAll && user?.collegeId
            ? { collegeId: user.collegeId }
            : {};
      const deptParams = showAll
        ? { page: 0, size: 100, allColleges: true }
        : { page: 0, size: 100, ...activeCollegeParam };
      const scopedParams = { page: 0, size: 100, ...activeCollegeParam };

      const [deptRes, facRes, progRes, collegeRes] = await Promise.all([
        apiClient.get('/api/v1/departments', { params: deptParams }),
        apiClient.get('/api/v1/faculty', { params: scopedParams }).catch(() => null),
        apiClient.get('/api/v1/programs', { params: scopedParams }).catch(() => null),
        apiClient.get('/api/v1/colleges').catch(() => null),
      ]);
      const deptRows = deptRes.data?.data?.content ?? deptRes.data?.data;
      setDepartments(Array.isArray(deptRows) ? deptRows : []);
      const facRows = facRes?.data?.data?.content ?? facRes?.data?.data;
      setFacultyUsers(Array.isArray(facRows) ? facRows.filter((f: Faculty) => Boolean(f.userId)) : []);
      const progRows = progRes?.data?.data?.content ?? progRes?.data?.data;
      setPrograms(Array.isArray(progRows) ? progRows : []);
      const collegeRows = collegeRes?.data?.data;
      setColleges(Array.isArray(collegeRows) ? collegeRows : []);
    } catch {
      setDepartments([]);
    } finally {
      setLoading(false);
    }
  }, [canManageDepartments, selectedCollegeFilter]);

  useEffect(() => {
    void fetchData();
  }, [fetchData]);

  const openCreateModal = () => {
    const user = getStoredUser();
    const defaultCollegeId =
      selectedCollegeFilter && selectedCollegeFilter !== 'ALL'
        ? selectedCollegeFilter
        : user?.collegeId
          ? String(user.collegeId)
          : colleges[0]?.id
            ? String(colleges[0].id)
            : '';
    setEditingDept(null);
    setForm({ ...EMPTY_FORM, collegeId: defaultCollegeId });
    setMsg(null);
    setModalOpen(true);
  };

  const openEditModal = (dept: Department) => {
    setEditingDept(dept);
    setForm({
      collegeId: dept.collegeId ? String(dept.collegeId) : '',
      code: dept.code || '',
      name: dept.name || '',
      hodUserId: dept.hodUserId ? String(dept.hodUserId) : '',
    });
    setMsg(null);
    setModalOpen(true);
  };

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    setMsg(null);

    try {
      const user = getStoredUser();
      const targetCollegeId = editingDept?.collegeId || (form.collegeId ? Number(form.collegeId) : user?.collegeId);
      const payload = {
        collegeId: targetCollegeId || undefined,
        code: form.code.toUpperCase().trim(),
        name: form.name.trim(),
        hodUserId: form.hodUserId ? Number(form.hodUserId) : null,
      };

      const res = editingDept
        ? await apiClient.put(`/api/v1/departments/${editingDept.publicId}`, payload)
        : await apiClient.post('/api/v1/departments', payload);

      if (!res.data?.success || !res.data?.data) {
        throw new Error(res.data?.message || 'Department save failed');
      }

      setPageFeedback({
        type: 'success',
        text: editingDept
          ? `Department ${payload.code} updated successfully.`
          : `Department ${payload.code} created successfully.`,
      });
      setModalOpen(false);
      setEditingDept(null);
      setForm(EMPTY_FORM);
      await fetchData();
    } catch (err: any) {
      setMsg({
        type: 'error',
        text: err.response?.data?.message || err.message || 'Failed to save department',
      });
    } finally {
      setSubmitting(false);
    }
  };

  const handleDeleteConfirm = async () => {
    if (!deletingDept?.publicId) return;
    const target = deletingDept;
    setDeletingDept(null);
    setPageFeedback(null);
    try {
      await apiClient.delete(`/api/v1/departments/${target.publicId}`);
      setPageFeedback({
        type: 'success',
        text: `Department "${target.name}" (${target.code}) removed.`,
      });
      await fetchData();
    } catch (err: any) {
      setPageFeedback({
        type: 'error',
        text: err.response?.data?.message || 'Failed to delete department.',
      });
    }
  };

  const columns: Column<Department>[] = [
    {
      header: 'Department Code & Name',
      accessor: (row) => (
        <div className="flex items-center gap-2.5">
          <div className="px-2 h-8 min-w-10 rounded-lg bg-emerald-50 text-emerald-700 flex items-center justify-center font-bold text-xs font-mono">
            {row.code}
          </div>
          <div>
            <div className="font-bold text-slate-900">{row.name}</div>
            <div className="text-[11px] text-slate-500">
              {row.collegeName || 'Academic department'}
              {row.universityCode ? ` · ${row.universityCode}` : ''}
            </div>
          </div>
        </div>
      ),
    },
    {
      header: 'Head of Department (HOD)',
      accessor: (row) => (
        <div className="flex items-center gap-1.5 text-xs text-slate-700">
          <UserCheck className="w-4 h-4 text-emerald-600" />
          <span className="font-semibold">{row.hodName || 'Unassigned'}</span>
        </div>
      ),
    },
    {
      header: 'Degree Programs',
      accessor: (row) => {
        const linked = programs.filter((p) => p.departmentId === row.id);
        return linked.length > 0 ? (
          <div className="flex flex-wrap gap-1">
            {linked.map((p) => (
              <span
                key={p.id}
                className="text-[11px] font-semibold px-2 py-0.5 rounded bg-sky-50 text-sky-700 border border-sky-100"
              >
                {p.code}
              </span>
            ))}
          </div>
        ) : (
          <span className="text-[11px] text-slate-400 italic">None linked yet</span>
        );
      },
    },
  ];

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
        <div>
          <div className="text-xs font-semibold text-emerald-600 uppercase tracking-wider">
            Academic Organization
          </div>
          <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight mt-0.5">
            Academic Departments &amp; HOD Allocation
          </h1>
          <p className="text-xs text-slate-500 mt-1">
            {canManageDepartments
              ? 'Add, edit, and remove academic departments and assign heads of department (HOD).'
              : 'View departments and their academic programs for your institute.'}
          </p>
        </div>

        {canManageDepartments && (
          <button
            onClick={openCreateModal}
            className="px-4 py-2 bg-emerald-600 hover:bg-emerald-700 text-white rounded-xl text-xs font-bold shadow-sm shadow-emerald-600/20 flex items-center gap-1.5 transition-all"
          >
            <PlusCircle className="w-4 h-4" />
            <span>Add Department</span>
          </button>
        )}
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

      {canManageDepartments && colleges.length > 0 && (
        <div className="flex flex-wrap items-center justify-between gap-3 bg-white p-3.5 rounded-2xl border border-slate-200">
          <div className="flex flex-wrap items-center gap-2.5">
            <label className="text-xs font-semibold text-slate-600">Institute Filter:</label>
            <select
              value={selectedCollegeFilter}
              onChange={(e) => setSelectedCollegeFilter(e.target.value)}
              className="px-3 py-1.5 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
            >
              <option value="ALL">All Accessible Institutes ({colleges.length})</option>
              {colleges.map((c) => (
                <option key={c.id} value={String(c.id)}>
                  {c.code} — {c.name}
                </option>
              ))}
            </select>
          </div>
          <span className="text-xs font-mono font-semibold text-slate-600">
            Showing {departments.length} department{departments.length === 1 ? '' : 's'}
          </span>
        </div>
      )}

      <DataTable
        columns={columns}
        data={departments}
        loading={loading}
        searchPlaceholder="Filter departments by code or name..."
        actions={canManageDepartments ? (row) => (
          <>
            <button
              type="button"
              title="Edit department"
              onClick={() => openEditModal(row)}
              className="p-1.5 rounded-lg border border-slate-200 text-slate-600 hover:bg-amber-50 hover:text-amber-700 transition-colors"
            >
              <Pencil className="w-3.5 h-3.5" />
            </button>
            <button
              type="button"
              title="Delete department"
              onClick={() => setDeletingDept(row)}
              className="p-1.5 rounded-lg border border-slate-200 text-slate-600 hover:bg-rose-50 hover:text-rose-700 transition-colors"
            >
              <Trash2 className="w-3.5 h-3.5" />
            </button>
          </>
        ) : undefined}
      />

      {/* Create / Edit Modal */}
      {modalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/60 backdrop-blur-xs">
          <div className="w-full max-w-md bg-white rounded-2xl shadow-2xl border border-slate-200 overflow-hidden animate-in fade-in zoom-in-95">
            <div className="p-4 border-b border-slate-100 flex items-center justify-between bg-slate-50">
              <h3 className="text-sm font-bold text-slate-900">
                {editingDept ? `Edit Department (${editingDept.code})` : 'Add Academic Department'}
              </h3>
              <button
                onClick={() => {
                  setModalOpen(false);
                  setEditingDept(null);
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

              {canManageDepartments && (
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Institute / College</label>
                  <select
                    required
                    disabled={Boolean(editingDept)}
                    value={form.collegeId}
                    onChange={(e) => setForm({ ...form, collegeId: e.target.value })}
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800 disabled:bg-slate-50"
                  >
                    <option value="">Select institute</option>
                    {colleges.map((c) => (
                      <option key={c.id} value={String(c.id)}>
                        {c.code} — {c.name}
                      </option>
                    ))}
                  </select>
                </div>
              )}

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Department Code</label>
                <input
                  type="text"
                  required
                  placeholder="e.g. MECH"
                  value={form.code}
                  onChange={(e) => setForm({ ...form, code: e.target.value })}
                  className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs uppercase font-mono text-slate-800"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Department Name</label>
                <input
                  type="text"
                  required
                  placeholder="e.g. Mechanical Engineering"
                  value={form.name}
                  onChange={(e) => setForm({ ...form, name: e.target.value })}
                  className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">
                  Head of Department (Optional)
                </label>
                <select
                  value={form.hodUserId}
                  onChange={(e) => setForm({ ...form, hodUserId: e.target.value })}
                  className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                >
                  <option value="">Unassigned</option>
                  {facultyUsers.map((f) => (
                    <option key={f.id} value={f.userId}>
                      {f.firstName} {f.lastName} ({f.employeeId})
                    </option>
                  ))}
                </select>
                {facultyUsers.length === 0 && (
                  <p className="text-[11px] text-slate-400 mt-1">
                    Only faculty members with linked login accounts can be assigned as HOD.
                  </p>
                )}
              </div>

              <div className="pt-2 flex justify-end gap-2 border-t border-slate-100">
                <button
                  type="button"
                  onClick={() => {
                    setModalOpen(false);
                    setEditingDept(null);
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
                  {submitting ? 'Saving...' : editingDept ? 'Save Changes' : 'Create Department'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      <ConfirmDialog
        isOpen={Boolean(deletingDept)}
        title="Delete Department"
        message={`Delete department "${deletingDept?.name || ''}" (${deletingDept?.code || ''})? Existing historical records will be preserved.`}
        confirmLabel="Delete Department"
        isDestructive
        onConfirm={() => void handleDeleteConfirm()}
        onCancel={() => setDeletingDept(null)}
      />
    </div>
  );
}
