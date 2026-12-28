'use client';

import React, { useState, useEffect, useCallback } from 'react';
import Link from 'next/link';
import {
  Users,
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
import { AdminUserDto, College, Department } from '@/lib/types';
import { getStoredUser } from '@/lib/auth';

const EMPTY_FORM = {
  username: '',
  email: '',
  password: '',
  firstName: '',
  lastName: '',
  phoneNumber: '',
  collegeId: '',
  departmentId: '',
  status: 'ACTIVE',
};

export default function TenantAdminsPage() {
  const [admins, setAdmins] = useState<AdminUserDto[]>([]);
  const [colleges, setColleges] = useState<College[]>([]);
  const [collegesLoading, setCollegesLoading] = useState(true);
  const [collegeLoadError, setCollegeLoadError] = useState<string | null>(null);
  const [activeCollegeId, setActiveCollegeId] = useState('');
  const [departments, setDepartments] = useState<Department[]>([]);
  const [departmentsLoading, setDepartmentsLoading] = useState(true);
  const [departmentLoadError, setDepartmentLoadError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [modalOpen, setModalOpen] = useState(false);
  const [editingAdmin, setEditingAdmin] = useState<AdminUserDto | null>(null);
  const [deletingAdmin, setDeletingAdmin] = useState<AdminUserDto | null>(null);
  const [form, setForm] = useState(EMPTY_FORM);
  const [submitting, setSubmitting] = useState(false);
  const [statusMsg, setStatusMsg] = useState<{ type: 'success' | 'error'; text: string } | null>(null);
  const [pageFeedback, setPageFeedback] = useState<{ type: 'success' | 'error'; text: string } | null>(null);
  const [departmentRefresh, setDepartmentRefresh] = useState(0);

  const fetchAdmins = useCallback(async (collegeId?: string) => {
    setLoading(true);
    try {
      const res = await apiClient.get('/api/v1/tenant-admin/admins', {
        params: collegeId ? { collegeId: Number(collegeId) } : undefined,
      });
      if (res.data?.success && Array.isArray(res.data.data)) {
        setAdmins(res.data.data);
      } else {
        setAdmins([]);
      }
    } catch {
      setAdmins([]);
    } finally {
      setLoading(false);
    }
  }, []);

  const fetchColleges = useCallback(async () => {
    setCollegesLoading(true);
    setCollegeLoadError(null);
    try {
      const res = await apiClient.get('/api/v1/colleges');
      const rows = res.data?.data;
      if (!Array.isArray(rows)) throw new Error('The institution list response was not in the expected format.');
      setColleges(rows);
      const preferredCollegeId = getStoredUser()?.collegeId;
      setActiveCollegeId((current) => {
        if (current && rows.some((college: College) => String(college.id) === current)) return current;
        const preferred = rows.find((college: College) => college.id === preferredCollegeId);
        return preferred ? String(preferred.id) : rows[0] ? String(rows[0].id) : '';
      });
    } catch (error: any) {
      setColleges([]);
      setCollegeLoadError(error?.response?.data?.message || error?.message || 'Could not load institutions.');
    } finally {
      setCollegesLoading(false);
    }
  }, []);

  useEffect(() => {
    void fetchColleges();
  }, [fetchColleges]);

  useEffect(() => {
    if (activeCollegeId) void fetchAdmins(activeCollegeId);
  }, [activeCollegeId, fetchAdmins]);

  useEffect(() => {
    setDepartments([]);
    setDepartmentLoadError(null);
    if (!modalOpen || !form.collegeId) {
      setDepartmentsLoading(false);
      return;
    }
    const controller = new AbortController();
    setDepartmentsLoading(true);
    apiClient.get('/api/v1/departments', {
      params: { collegeId: Number(form.collegeId), page: 0, size: 100 },
      signal: controller.signal,
    }).then((res) => {
      const rows = res.data?.data?.content ?? res.data?.data;
      if (!Array.isArray(rows)) throw new Error('The department list response was not in the expected format.');
      setDepartments(rows.filter((department: Department) => String(department.collegeId) === form.collegeId));
    }).catch((error: any) => {
      if (controller.signal.aborted) return;
      setDepartments([]);
      setDepartmentLoadError(error?.response?.data?.message || error?.message || 'Could not load departments.');
    }).finally(() => {
      if (!controller.signal.aborted) setDepartmentsLoading(false);
    });
    return () => controller.abort();
  }, [modalOpen, form.collegeId, departmentRefresh]);

  useRealtimeRefresh(['ADMIN', 'USER', 'DEPARTMENT'], () => {
    if (activeCollegeId) void fetchAdmins(activeCollegeId);
    void fetchColleges();
    if (modalOpen && form.collegeId) setDepartmentRefresh((current) => current + 1);
  });

  const openCreateModal = () => {
    setEditingAdmin(null);
    const preferredCollegeId = getStoredUser()?.collegeId;
    const selectedCollege = colleges.find((college) => String(college.id) === activeCollegeId)
      || colleges.find((college) => college.id === preferredCollegeId)
      || colleges[0];
    setForm({ ...EMPTY_FORM, collegeId: selectedCollege ? String(selectedCollege.id) : '' });
    setStatusMsg(null);
    setModalOpen(true);
  };

  const openEditModal = (row: AdminUserDto) => {
    setEditingAdmin(row);
    setForm({
      username: row.username || '',
      email: row.email || '',
      password: '',
      firstName: row.firstName || '',
      lastName: row.lastName || '',
      phoneNumber: row.phoneNumber || '',
      collegeId: row.collegeId ? String(row.collegeId) : '',
      departmentId: row.assignedDepartments?.[0]?.departmentId
        ? String(row.assignedDepartments[0].departmentId)
        : '',
      status: row.status || 'ACTIVE',
    });
    setStatusMsg(null);
    setModalOpen(true);
  };

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    setStatusMsg(null);

    const selectedDepartment = departments.find((department) =>
      String(department.id) === form.departmentId && String(department.collegeId) === form.collegeId
    );
    if (!form.collegeId || !form.departmentId || !selectedDepartment) {
      setStatusMsg({ type: 'error', text: 'Choose a department belonging to the selected institution.' });
      return;
    }
    setSubmitting(true);

    try {
      const departmentIds = form.departmentId ? [Number(form.departmentId)] : [];
      const res = editingAdmin
        ? await apiClient.put(`/api/v1/tenant-admin/admins/${editingAdmin.id}`, {
            email: form.email.trim(),
            firstName: form.firstName.trim(),
            lastName: form.lastName.trim(),
            phoneNumber: form.phoneNumber.trim(),
            status: form.status,
            collegeId: form.collegeId ? Number(form.collegeId) : undefined,
            departmentIds,
          })
        : await apiClient.post('/api/v1/tenant-admin/admins', {
            username: form.username.trim(),
            email: form.email.trim(),
            password: form.password,
            firstName: form.firstName.trim(),
            lastName: form.lastName.trim(),
            phoneNumber: form.phoneNumber.trim(),
            collegeId: form.collegeId ? Number(form.collegeId) : undefined,
            departmentIds,
          });

      if (!res.data?.success || !res.data?.data) {
        throw new Error(res.data?.message || 'Failed to save admin');
      }
      setPageFeedback({
        type: 'success',
        text: editingAdmin
          ? `Admin @${editingAdmin.username} updated successfully.`
          : `Admin @${form.username} provisioned successfully.`,
      });
      setModalOpen(false);
      setEditingAdmin(null);
      setForm(EMPTY_FORM);
      setActiveCollegeId(form.collegeId);
      await fetchAdmins(form.collegeId);
    } catch (err: any) {
      setStatusMsg({ type: 'error', text: err.response?.data?.message || err.message || 'Failed to save admin' });
    } finally {
      setSubmitting(false);
    }
  };

  const handleDeleteConfirm = async () => {
    if (!deletingAdmin) return;
    const target = deletingAdmin;
    setDeletingAdmin(null);
    setPageFeedback(null);
    try {
      await apiClient.delete(`/api/v1/tenant-admin/admins/${target.id}`);
      setPageFeedback({ type: 'success', text: `Admin @${target.username} removed.` });
      if (activeCollegeId) await fetchAdmins(activeCollegeId);
    } catch (err: any) {
      setPageFeedback({ type: 'error', text: err.response?.data?.message || 'Failed to remove admin.' });
    }
  };

  const columns: Column<AdminUserDto>[] = [
    {
      header: 'Admin Identity',
      accessor: (row) => (
        <div className="flex items-center gap-2.5">
          <div className="w-8 h-8 rounded-lg bg-indigo-50 text-indigo-700 flex items-center justify-center font-bold text-xs">
            {row.firstName ? row.firstName[0] : row.username[0]}
          </div>
          <div>
            <div className="font-bold text-slate-900">
              {row.firstName} {row.lastName}
            </div>
            <div className="text-[11px] font-mono text-slate-500">@{row.username}</div>
          </div>
        </div>
      ),
    },
    {
      header: 'Contact Info',
      accessor: (row) => (
        <div>
          <div className="text-slate-800 font-mono text-xs">{row.email}</div>
          <div className="text-[11px] text-slate-400">{row.phoneNumber || '—'}</div>
        </div>
      ),
    },
    {
      header: 'Roles',
      accessor: (row) => (
        <div className="flex flex-wrap gap-1">
          {row.roles?.map((r) => (
            <span
              key={r}
              className="text-[10px] font-mono font-bold px-2 py-0.5 rounded bg-indigo-50 text-indigo-700 border border-indigo-100"
            >
              {r.replace('ROLE_', '')}
            </span>
          ))}
        </div>
      ),
    },
    {
      header: 'Assigned Department Scope',
      accessor: (row) => (
        <div className="flex flex-wrap gap-1">
          {row.assignedDepartments && row.assignedDepartments.length > 0 ? (
            row.assignedDepartments.map((d) => (
              <span
                key={d.departmentId}
                className="text-[11px] font-medium px-2 py-0.5 rounded bg-emerald-50 text-emerald-700 border border-emerald-200"
              >
                {d.departmentCode} · {d.departmentName}
              </span>
            ))
          ) : (
            <span className="text-[11px] text-amber-600 italic">No department assigned</span>
          )}
        </div>
      ),
    },
    {
      header: 'Status',
      accessor: (row) => (
        <span
          className={`inline-flex items-center gap-1 px-2 py-0.5 rounded-full text-[10px] font-bold border ${
            row.status === 'ACTIVE'
              ? 'bg-emerald-50 text-emerald-700 border-emerald-200'
              : 'bg-rose-50 text-rose-700 border-rose-200'
          }`}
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
          <div className="text-xs font-semibold text-indigo-600 uppercase tracking-wider">
            College Administration
          </div>
          <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight mt-0.5">
            College Administrators &amp; Department Delegation
          </h1>
          <p className="text-xs text-slate-500 mt-1">
            Add, update, and remove departmental admin accounts and their department scopes.
          </p>
        </div>

        <button
          onClick={openCreateModal}
          disabled={collegesLoading || Boolean(collegeLoadError) || colleges.length === 0}
          className="px-4 py-2 bg-indigo-600 hover:bg-indigo-700 disabled:opacity-50 text-white rounded-xl text-xs font-bold shadow-sm shadow-indigo-600/20 flex items-center gap-1.5 transition-all"
        >
          <PlusCircle className="w-4 h-4" />
          <span>Provision Department Admin Account</span>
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

      <div className="flex items-center gap-2 text-xs">
        <label htmlFor="admin-list-college" className="font-semibold text-slate-600">Institution</label>
        <select
          id="admin-list-college"
          value={activeCollegeId}
          disabled={collegesLoading || Boolean(collegeLoadError)}
          onChange={(event) => setActiveCollegeId(event.target.value)}
          className="max-w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-xs text-slate-800"
        >
          <option value="">Select institution</option>
          {colleges.map((college) => <option key={college.id} value={String(college.id)}>{college.code} - {college.name}</option>)}
        </select>
      </div>

      <DataTable
        columns={columns}
        data={admins}
        loading={loading}
        searchPlaceholder="Filter admins by username, email, or department..."
        actions={(row) => (
          <>
            <button
              type="button"
              title="Edit admin"
              onClick={() => openEditModal(row)}
              className="p-1.5 rounded-lg border border-slate-200 text-slate-600 hover:bg-amber-50 hover:text-amber-700 transition-colors"
            >
              <Pencil className="w-3.5 h-3.5" />
            </button>
            <button
              type="button"
              title="Remove admin"
              onClick={() => setDeletingAdmin(row)}
              className="p-1.5 rounded-lg border border-slate-200 text-slate-600 hover:bg-rose-50 hover:text-rose-700 transition-colors"
            >
              <Trash2 className="w-3.5 h-3.5" />
            </button>
          </>
        )}
      />

      {/* Create / Edit Admin Modal */}
      {modalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/60 backdrop-blur-xs">
          <div className="w-full max-w-lg bg-white rounded-2xl shadow-2xl border border-slate-200 overflow-hidden">
            <div className="p-5 border-b border-slate-100 flex items-center justify-between bg-slate-50">
              <div className="flex items-center gap-2">
                <div className="w-8 h-8 rounded-lg bg-indigo-100 text-indigo-700 flex items-center justify-center font-bold">
                  <Users className="w-4 h-4" />
                </div>
                <div>
                  <h3 className="text-sm font-bold text-slate-900">
                    {editingAdmin ? `Edit Admin (@${editingAdmin.username})` : 'Provision Department Admin'}
                  </h3>
                  <p className="text-[11px] text-slate-500">
                    {editingAdmin ? 'Update contact details, status, and department scope.' : 'Creates institutional user mapped to department scope.'}
                  </p>
                </div>
              </div>
              <button
                onClick={() => {
                  setModalOpen(false);
                  setEditingAdmin(null);
                }}
                className="text-slate-400 hover:text-slate-600"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <form onSubmit={handleSave} className="p-5 space-y-3.5">
              {statusMsg && (
                <div
                  className={`p-3 rounded-xl text-xs flex items-center gap-2 ${
                    statusMsg.type === 'success'
                      ? 'bg-emerald-50 text-emerald-800 border border-emerald-200'
                      : 'bg-rose-50 text-rose-800 border border-rose-200'
                  }`}
                >
                  {statusMsg.type === 'success' ? (
                    <CheckCircle2 className="w-4 h-4 flex-shrink-0" />
                  ) : (
                    <AlertCircle className="w-4 h-4 flex-shrink-0" />
                  )}
                  <span>{statusMsg.text}</span>
                </div>
              )}

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Institute / College</label>
                <select
                  required
                  value={form.collegeId}
                  disabled={Boolean(editingAdmin) || collegesLoading || Boolean(collegeLoadError)}
                  onChange={(e) => setForm((current) => ({ ...current, collegeId: e.target.value, departmentId: '' }))}
                  className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800 focus:outline-none focus:border-indigo-500 disabled:opacity-60"
                >
                  <option value="">{collegesLoading ? 'Loading institutions…' : 'Select an institution'}</option>
                  {colleges.map((college) => (
                    <option key={college.id} value={String(college.id)}>{college.code} - {college.name}</option>
                  ))}
                </select>
                {collegeLoadError && <p role="alert" className="mt-1 text-xs text-rose-600">{collegeLoadError}</p>}
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">First Name</label>
                  <input
                    type="text"
                    required
                    value={form.firstName}
                    onChange={(e) => setForm({ ...form, firstName: e.target.value })}
                    placeholder="e.g. John"
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800 focus:outline-none focus:border-indigo-500"
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Last Name</label>
                  <input
                    type="text"
                    value={form.lastName}
                    onChange={(e) => setForm({ ...form, lastName: e.target.value })}
                    placeholder="e.g. Doe"
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800 focus:outline-none focus:border-indigo-500"
                  />
                </div>
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Username</label>
                  <input
                    type="text"
                    required
                    disabled={Boolean(editingAdmin)}
                    value={form.username}
                    onChange={(e) => setForm({ ...form, username: e.target.value })}
                    placeholder="e.g. admin_cse"
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800 font-mono focus:outline-none focus:border-indigo-500 disabled:bg-slate-50"
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Institutional Email</label>
                  <input
                    type="email"
                    required
                    value={form.email}
                    onChange={(e) => setForm({ ...form, email: e.target.value })}
                    placeholder="admin.cse@college.erp"
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800 font-mono focus:outline-none focus:border-indigo-500"
                  />
                </div>
              </div>

              <div className="grid grid-cols-2 gap-3">
                {!editingAdmin ? (
                  <div>
                    <label className="block text-xs font-semibold text-slate-700 mb-1">Password</label>
                    <input
                      type="password"
                      required
                      minLength={12}
                      maxLength={72}
                      value={form.password}
                      onChange={(e) => setForm({ ...form, password: e.target.value })}
                      className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800 focus:outline-none focus:border-indigo-500"
                    />
                  </div>
                ) : (
                  <div>
                    <label className="block text-xs font-semibold text-slate-700 mb-1">Status</label>
                    <select
                      value={form.status}
                      onChange={(e) => setForm({ ...form, status: e.target.value })}
                      className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800 focus:outline-none focus:border-indigo-500"
                    >
                      <option value="ACTIVE">ACTIVE</option>
                      <option value="INACTIVE">INACTIVE</option>
                    </select>
                  </div>
                )}

                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Department Allocation</label>
                  <select
                    required
                    value={form.departmentId}
                    disabled={departmentsLoading || !form.collegeId || Boolean(departmentLoadError)}
                    onChange={(e) => setForm((current) => ({ ...current, departmentId: e.target.value }))}
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800 focus:outline-none focus:border-indigo-500 disabled:opacity-60"
                  >
                    <option value="" disabled>
                      {departmentsLoading ? 'Loading departments…' : !form.collegeId ? 'Select an institution first' : 'Select a department'}
                    </option>
                    {departments.map((dept) => (
                      <option key={dept.id} value={dept.id}>
                        {dept.code} - {dept.name}
                      </option>
                    ))}
                  </select>
                  {departmentLoadError && <p role="alert" className="mt-1 text-xs text-rose-600">{departmentLoadError}</p>}
                  {!departmentsLoading && form.collegeId && !departmentLoadError && departments.length === 0 && (
                    <p className="mt-1 text-xs text-amber-700">No departments are configured for this institution.</p>
                  )}
                  {!departmentLoadError && !departmentsLoading && form.collegeId && departments.length === 0 ? (
                    <p className="mt-1 text-xs text-amber-700">
                      No departments are set up for this institute.{' '}
                      <Link href="/admin/departments" className="font-semibold underline">Add a department</Link>
                      {' '}and return here to allocate it.
                    </p>
                  ) : null}
                </div>
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Phone Number</label>
                <input
                  type="text"
                  value={form.phoneNumber}
                  onChange={(e) => setForm({ ...form, phoneNumber: e.target.value })}
                  placeholder="+91-9876543210"
                  className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800 font-mono focus:outline-none focus:border-indigo-500"
                />
              </div>

              <div className="pt-2 flex items-center justify-end gap-2 border-t border-slate-100">
                <button
                  type="button"
                  onClick={() => {
                    setModalOpen(false);
                    setEditingAdmin(null);
                  }}
                  className="px-4 py-2 rounded-xl text-xs font-semibold text-slate-600 hover:bg-slate-100"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={submitting || departmentsLoading || departments.length === 0}
                  className="px-4 py-2 bg-indigo-600 hover:bg-indigo-700 disabled:opacity-50 text-white rounded-xl text-xs font-bold shadow-sm"
                >
                  {submitting ? 'Saving...' : editingAdmin ? 'Save Changes' : 'Provision Department Admin'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      <ConfirmDialog
        isOpen={Boolean(deletingAdmin)}
        title="Remove Administrator"
        message={`Remove administrator "@${deletingAdmin?.username || ''}" and revoke their department assignments?`}
        confirmLabel="Remove Admin"
        isDestructive
        onConfirm={() => void handleDeleteConfirm()}
        onCancel={() => setDeletingAdmin(null)}
      />
    </div>
  );
}
