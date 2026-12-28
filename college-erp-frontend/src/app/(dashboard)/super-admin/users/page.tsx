'use client';

import React, { useState, useEffect, useCallback, useMemo } from 'react';
import {
  Users,
  UserCog,
  ShieldCheck,
  PlusCircle,
  X,
  CheckCircle2,
  AlertCircle,
  Pencil,
  Trash2,
} from 'lucide-react';
import apiClient from '@/lib/api';
import { useRealtimeRefresh } from '@/lib/realtime';
import DataTable, { Column } from '@/components/shared/DataTable';
import ConfirmDialog from '@/components/shared/ConfirmDialog';
import { College, Department } from '@/lib/types';
import { ROLE_DEPARTMENT_ADMIN } from '@/lib/auth';

interface RoleSummary {
  id: number;
  publicId: string;
  name: string;
  description?: string;
  permissionCount: number;
}

interface DepartmentRef {
  departmentId: number;
  departmentCode: string;
  departmentName: string;
}

interface PlatformUser {
  id: number;
  publicId: string;
  username: string;
  email: string;
  firstName: string;
  lastName?: string;
  phoneNumber?: string;
  status: string;
  tenantId?: string;
  collegeId?: number;
  collegeCode?: string;
  collegeName?: string;
  roles: string[];
  assignedDepartments: DepartmentRef[];
  createdAt?: string;
}

const ROLE_FILTER_TABS = [
  { key: 'ALL', label: 'All Users' },
  { key: 'ROLE_TENANT_ADMIN', label: 'Tenant Admins' },
  { key: 'ROLE_ADMIN', label: 'College Admins' },
  { key: 'ROLE_DEPARTMENT_ADMIN', label: 'Dept Admins' },
  { key: 'ROLE_FACULTY', label: 'Faculty' },
  { key: 'ROLE_STUDENT', label: 'Students' },
  { key: 'ROLE_SUPER_ADMIN', label: 'Super Admins' },
];

const EMPTY_FORM = {
  username: '',
  email: '',
  password: '',
  firstName: '',
  lastName: '',
  phoneNumber: '',
  roleName: 'ROLE_TENANT_ADMIN',
  collegeId: '',
  departmentId: '',
  status: 'ACTIVE',
};

export default function SuperAdminUsersPage() {
  const [users, setUsers] = useState<PlatformUser[]>([]);
  const [roles, setRoles] = useState<RoleSummary[]>([]);
  const [colleges, setColleges] = useState<College[]>([]);
  const [departments, setDepartments] = useState<Department[]>([]);
  const [departmentsLoading, setDepartmentsLoading] = useState(false);
  const [departmentLoadError, setDepartmentLoadError] = useState<string | null>(null);
  const [scopeChangeNotice, setScopeChangeNotice] = useState<string | null>(null);
  const [roleFilter, setRoleFilter] = useState<string>('ALL');
  const [collegeFilter, setCollegeFilter] = useState<string>('');
  const [loading, setLoading] = useState(true);

  const [modalOpen, setModalOpen] = useState(false);
  const [editingUser, setEditingUser] = useState<PlatformUser | null>(null);
  const [deletingUser, setDeletingUser] = useState<PlatformUser | null>(null);
  const [form, setForm] = useState(EMPTY_FORM);
  const [saving, setSaving] = useState(false);
  const [modalMsg, setModalMsg] = useState<{ type: 'success' | 'error'; text: string } | null>(null);
  const [feedback, setFeedback] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  const fetchAll = useCallback(async () => {
    setLoading(true);
    try {
      const [usersRes, rolesRes, collegesRes] = await Promise.all([
        apiClient.get('/api/v1/super-admin/users'),
        apiClient.get('/api/v1/super-admin/roles'),
        apiClient.get('/api/v1/colleges'),
      ]);
      setUsers(Array.isArray(usersRes.data?.data) ? usersRes.data.data : []);
      setRoles(Array.isArray(rolesRes.data?.data) ? rolesRes.data.data : []);
      setColleges(Array.isArray(collegesRes.data?.data) ? collegesRes.data.data : []);
    } catch (err: any) {
      setFeedback({ type: 'error', text: err?.response?.data?.message || 'Failed to load users and roles.' });
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void fetchAll();
  }, [fetchAll]);

  useRealtimeRefresh(['USER', 'ROLE', 'ADMIN', 'FACULTY', 'STUDENT', 'COLLEGE', 'DEPARTMENT'], () => {
    void fetchAll();
  });

  // Load departments when a college is selected inside the modal (for ROLE_ADMIN department scope)
  useEffect(() => {
    setDepartments([]);
    setDepartmentLoadError(null);
    if (!modalOpen || !form.collegeId) return;
    let active = true;
    setDepartmentsLoading(true);
    apiClient
      .get('/api/v1/departments', { params: { collegeId: Number(form.collegeId), page: 0, size: 100 } })
      .then((res) => {
        const rows = res.data?.data?.content ?? res.data?.data;
        if (active) setDepartments(Array.isArray(rows) ? rows : []);
      })
      .catch((err) => {
        if (!active) return;
        setDepartments([]);
        setDepartmentLoadError(err?.response?.data?.message || 'Departments could not be loaded. Try again before saving this assignment.');
      })
      .finally(() => { if (active) setDepartmentsLoading(false); });
    return () => { active = false; };
  }, [modalOpen, form.collegeId]);

  const filteredUsers = useMemo(
    () =>
      users.filter((u) => {
        if (roleFilter !== 'ALL' && !(u.roles || []).includes(roleFilter)) return false;
        if (collegeFilter && String(u.collegeId || '') !== collegeFilter) return false;
        return true;
      }),
    [users, roleFilter, collegeFilter]
  );

  const openCreateModal = () => {
    setEditingUser(null);
    setModalMsg(null);
    setScopeChangeNotice(null);
    setForm({
      ...EMPTY_FORM,
      roleName: roleFilter !== 'ALL' ? roleFilter : 'ROLE_TENANT_ADMIN',
      collegeId: colleges[0]?.id ? String(colleges[0].id) : '',
    });
    setModalOpen(true);
  };

  const openEditModal = (u: PlatformUser) => {
    setEditingUser(u);
    setModalMsg(null);
    setScopeChangeNotice(null);
    setForm({
      username: u.username || '',
      email: u.email || '',
      password: '',
      firstName: u.firstName || '',
      lastName: u.lastName || '',
      phoneNumber: u.phoneNumber || '',
      roleName: u.roles?.includes(ROLE_DEPARTMENT_ADMIN) ? ROLE_DEPARTMENT_ADMIN : (u.roles?.[0] || 'ROLE_TENANT_ADMIN'),
      collegeId: u.collegeId ? String(u.collegeId) : '',
      departmentId: u.assignedDepartments?.[0]?.departmentId
        ? String(u.assignedDepartments[0].departmentId)
        : '',
      status: u.status || 'ACTIVE',
    });
    setModalOpen(true);
  };

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    setModalMsg(null);
    try {
      const originalPrimaryRole = editingUser?.roles?.includes(ROLE_DEPARTMENT_ADMIN)
        ? ROLE_DEPARTMENT_ADMIN
        : editingUser?.roles?.[0];
      const roleNames = editingUser && form.roleName === originalPrimaryRole
        ? editingUser.roles
        : [form.roleName];
      const includesDepartmentAdmin = roleNames.includes(ROLE_DEPARTMENT_ADMIN);
      if (departmentLoadError && includesDepartmentAdmin) throw new Error(departmentLoadError);
      if (includesDepartmentAdmin && (!form.collegeId || !form.departmentId)) {
        throw new Error('Select a college and exactly one department for a Department Admin.');
      }
      const selectedDepartment = departments.find((department) =>
        String(department.id) === form.departmentId && String(department.collegeId) === form.collegeId
      );
      if (includesDepartmentAdmin && !selectedDepartment) {
        throw new Error('The selected department is not available under the selected college. Reload departments and choose a valid department.');
      }
      const departmentIds = form.departmentId ? [Number(form.departmentId)] : [];

      const payload = {
        username: form.username.trim(),
        email: form.email.trim(),
        firstName: form.firstName.trim(),
        lastName: form.lastName.trim() || undefined,
        phoneNumber: form.phoneNumber.trim() || undefined,
        collegeId: form.collegeId ? Number(form.collegeId) : null,
        roleNames,
        departmentIds,
        status: form.status,
        ...(form.password ? { password: form.password } : {}),
      };

      const res = editingUser
        ? await apiClient.put(`/api/v1/super-admin/users/${editingUser.publicId}`, payload)
        : await apiClient.post('/api/v1/super-admin/users', payload);

      if (!res.data?.success) throw new Error(res.data?.message || 'Could not save user');
      setFeedback({
        type: 'success',
        text: editingUser
          ? `User @${editingUser.username} updated successfully.`
          : `User @${payload.username} created with role ${form.roleName.replace('ROLE_', '')}.`,
      });
      setModalOpen(false);
      setEditingUser(null);
      setForm(EMPTY_FORM);
      setScopeChangeNotice(null);
      await fetchAll();
    } catch (err: any) {
      setModalMsg({ type: 'error', text: err?.response?.data?.message || err.message || 'Failed to save user.' });
    } finally {
      setSaving(false);
    }
  };

  const handleDeleteConfirm = async () => {
    if (!deletingUser) return;
    const target = deletingUser;
    setDeletingUser(null);
    setFeedback(null);
    try {
      await apiClient.delete(`/api/v1/super-admin/users/${target.publicId}`);
      setFeedback({ type: 'success', text: `User @${target.username} removed.` });
      await fetchAll();
    } catch (err: any) {
      setFeedback({ type: 'error', text: err?.response?.data?.message || 'Failed to remove user.' });
    }
  };

  const roleBadgeClass = (role: string) => {
    switch (role) {
      case 'ROLE_SUPER_ADMIN':
        return 'bg-purple-50 text-purple-700 border-purple-200';
      case 'ROLE_TENANT_ADMIN':
        return 'bg-indigo-50 text-indigo-700 border-indigo-200';
      case 'ROLE_ADMIN':
        return 'bg-sky-50 text-sky-700 border-sky-200';
      case 'ROLE_FACULTY':
        return 'bg-emerald-50 text-emerald-700 border-emerald-200';
      default:
        return 'bg-amber-50 text-amber-700 border-amber-200';
    }
  };

  const columns: Column<PlatformUser>[] = [
    {
      header: 'User Account',
      accessor: (row) => (
        <div className="flex items-center gap-2.5">
          <div className="w-8 h-8 rounded-lg bg-purple-50 text-purple-700 flex items-center justify-center font-bold text-xs">
            {(row.firstName || row.username)?.[0] || 'U'}
          </div>
          <div>
            <div className="font-bold text-slate-900">
              {row.firstName} {row.lastName || ''}
            </div>
            <div className="text-[11px] font-mono text-slate-500">@{row.username} · {row.email}</div>
          </div>
        </div>
      ),
    },
    {
      header: 'Role(s)',
      accessor: (row) => (
        <div className="flex flex-wrap gap-1">
          {row.roles.map((r) => (
            <span key={r} className={`text-[10px] font-mono font-bold px-2 py-0.5 rounded border ${roleBadgeClass(r)}`}>
              {r.replace('ROLE_', '')}
            </span>
          ))}
        </div>
      ),
    },
    {
      header: 'Institute / Department Scope',
      accessor: (row) => (
        <div>
          <div className="text-xs font-semibold text-slate-800">
            {row.collegeName ? `${row.collegeCode} — ${row.collegeName}` : 'All Institutions (Platform)'}
          </div>
          {row.assignedDepartments?.length > 0 && (
            <div className="flex flex-wrap gap-1 mt-1">
              {row.assignedDepartments.map((d) => (
                <span key={d.departmentId} className="text-[10px] font-mono px-1.5 py-0.5 rounded bg-emerald-50 text-emerald-700 border border-emerald-200">
                  {d.departmentCode}
                </span>
              ))}
            </div>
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
          <div className="text-xs font-semibold text-purple-600 uppercase tracking-wider">
            Platform user and role administration
          </div>
          <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight mt-0.5">
            Users &amp; Role Management
          </h1>
          <p className="text-xs text-slate-500 mt-1">
            Provision Tenant Admins, Department Admins, Faculty, Students, and manage RBAC role assignments across all colleges.
          </p>
        </div>
        <button
          onClick={openCreateModal}
          className="px-4 py-2 bg-purple-600 hover:bg-purple-700 text-white rounded-xl text-xs font-bold shadow-sm shadow-purple-600/20 flex items-center gap-1.5 transition-all"
        >
          <PlusCircle className="w-4 h-4" />
          <span>Add User / Assign Role</span>
        </button>
      </div>

      {/* Role Hierarchy Flow Banner */}
      <div className="bg-white rounded-2xl border border-slate-200 p-4 flex flex-wrap items-center gap-2 text-[11px] font-semibold text-slate-700">
        <ShieldCheck className="w-4 h-4 text-purple-600 shrink-0" />
        <span className="px-2 py-0.5 rounded bg-purple-50 text-purple-700 border border-purple-200">Super Admin (All + Institutes + Roles)</span>
        <span className="text-slate-400">→</span>
        <span className="px-2 py-0.5 rounded bg-indigo-50 text-indigo-700 border border-indigo-200">Tenant Admin (Departments + Admins)</span>
        <span className="text-slate-400">→</span>
        <span className="px-2 py-0.5 rounded bg-sky-50 text-sky-700 border border-sky-200">Admin (Dept Admins + Faculty + Students)</span>
        <span className="text-slate-400">→</span>
        <span className="px-2 py-0.5 rounded bg-emerald-50 text-emerald-700 border border-emerald-200">Faculty (Attendance, Marks, Exams)</span>
        <span className="text-slate-400">→</span>
        <span className="px-2 py-0.5 rounded bg-amber-50 text-amber-700 border border-amber-200">Student (Own Data)</span>
      </div>

      {feedback && (
        <div
          className={`p-3 rounded-xl text-xs flex items-center justify-between border ${
            feedback.type === 'success'
              ? 'bg-emerald-50 text-emerald-800 border-emerald-200'
              : 'bg-rose-50 text-rose-800 border-rose-200'
          }`}
        >
          <div className="flex items-center gap-2">
            {feedback.type === 'success' ? <CheckCircle2 className="w-4 h-4" /> : <AlertCircle className="w-4 h-4" />}
            <span>{feedback.text}</span>
          </div>
          <button onClick={() => setFeedback(null)} className="opacity-70 hover:opacity-100">
            <X className="w-3.5 h-3.5" />
          </button>
        </div>
      )}

      {/* Filter Bar */}
      <div className="flex flex-wrap items-center justify-between gap-3 bg-white p-3.5 rounded-2xl border border-slate-200">
        <div className="flex flex-wrap items-center gap-1.5">
          {ROLE_FILTER_TABS.map((t) => (
            <button
              key={t.key}
              type="button"
              onClick={() => setRoleFilter(t.key)}
              className={`px-3 py-1.5 rounded-xl text-xs font-bold transition-all ${
                roleFilter === t.key
                  ? 'bg-purple-600 text-white shadow-xs'
                  : 'bg-slate-50 border border-slate-200 text-slate-600 hover:bg-slate-100'
              }`}
            >
              {t.label}
            </button>
          ))}
        </div>

        <div className="flex items-center gap-2">
          <label className="text-xs font-semibold text-slate-600">Institute:</label>
          <select
            value={collegeFilter}
            onChange={(e) => setCollegeFilter(e.target.value)}
            className="px-3 py-1.5 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
          >
            <option value="">All Institutes</option>
            {colleges.map((c) => (
              <option key={c.id} value={String(c.id)}>
                {c.code} — {c.name}
              </option>
            ))}
          </select>
        </div>
      </div>

      <DataTable
        columns={columns}
        data={filteredUsers}
        loading={loading}
        searchPlaceholder="Search users by name, username, email, or institute..."
        emptyMessage="No users match the selected filters."
        actions={(row) => (
          <>
            <button
              type="button"
              title="Edit user & role"
              onClick={() => openEditModal(row)}
              className="p-1.5 rounded-lg border border-slate-200 text-slate-600 hover:bg-amber-50 hover:text-amber-700 transition-colors"
            >
              <Pencil className="w-3.5 h-3.5" />
            </button>
            <button
              type="button"
              title="Remove user"
              onClick={() => setDeletingUser(row)}
              className="p-1.5 rounded-lg border border-slate-200 text-slate-600 hover:bg-rose-50 hover:text-rose-700 transition-colors"
            >
              <Trash2 className="w-3.5 h-3.5" />
            </button>
          </>
        )}
      />

      {/* Available RBAC Roles Summary */}
      <div className="bg-white rounded-2xl border border-slate-200 p-4">
        <div className="flex items-center gap-2 mb-3">
          <UserCog className="w-4 h-4 text-slate-500" />
          <h2 className="text-xs font-bold uppercase tracking-wider text-slate-600">
            Configured RBAC Roles ({roles.length})
          </h2>
        </div>
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-2.5">
          {roles.map((r) => (
            <div key={r.id} className="p-3 rounded-xl bg-slate-50 border border-slate-200/80">
              <div className="flex items-center justify-between gap-2">
                <span className="font-mono text-xs font-bold text-slate-900">{r.name}</span>
                <span className="text-[10px] font-mono px-1.5 py-0.5 rounded bg-white border border-slate-200 text-slate-600">
                  {r.permissionCount} perms
                </span>
              </div>
              <p className="text-[11px] text-slate-500 mt-1">{r.description || 'System role'}</p>
            </div>
          ))}
        </div>
      </div>

      {/* Create / Edit Modal */}
      {modalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/60 backdrop-blur-xs">
          <div className="w-full max-w-lg bg-white rounded-2xl shadow-2xl border border-slate-200 overflow-hidden">
            <div className="p-5 border-b border-slate-100 flex items-center justify-between bg-slate-50">
              <div className="flex items-center gap-2">
                <div className="w-8 h-8 rounded-lg bg-purple-100 text-purple-700 flex items-center justify-center">
                  <Users className="w-4 h-4" />
                </div>
                <div>
                  <h3 className="text-sm font-bold text-slate-900">
                    {editingUser ? `Edit User (@${editingUser.username})` : 'Create User & Assign Role'}
                  </h3>
                  <p className="text-[11px] text-slate-500">Assign any tier role and institute/department scope.</p>
                </div>
              </div>
              <button onClick={() => setModalOpen(false)} className="text-slate-400 hover:text-slate-600">
                <X className="w-4 h-4" />
              </button>
            </div>

            <form onSubmit={handleSave} className="p-5 space-y-3.5">
              {modalMsg && (
                <div className="p-3 rounded-xl text-xs flex items-center gap-2 bg-rose-50 text-rose-800 border border-rose-200">
                  <AlertCircle className="w-4 h-4 shrink-0" />
                  <span>{modalMsg.text}</span>
                </div>
              )}

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">First Name</label>
                  <input
                    required
                    value={form.firstName}
                    onChange={(e) => setForm({ ...form, firstName: e.target.value })}
                    className="w-full px-3 py-2 border border-slate-200 rounded-xl text-xs"
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Last Name</label>
                  <input
                    value={form.lastName}
                    onChange={(e) => setForm({ ...form, lastName: e.target.value })}
                    className="w-full px-3 py-2 border border-slate-200 rounded-xl text-xs"
                  />
                </div>
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Username</label>
                  <input
                    required
                    disabled={Boolean(editingUser)}
                    value={form.username}
                    onChange={(e) => setForm({ ...form, username: e.target.value })}
                    className="w-full px-3 py-2 border border-slate-200 rounded-xl text-xs font-mono disabled:bg-slate-50"
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Email</label>
                  <input
                    type="email"
                    required
                    value={form.email}
                    onChange={(e) => setForm({ ...form, email: e.target.value })}
                    className="w-full px-3 py-2 border border-slate-200 rounded-xl text-xs font-mono"
                  />
                </div>
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">
                    {editingUser ? 'New Password (optional)' : 'Password (min 12 chars)'}
                  </label>
                  <input
                    type="password"
                    required={!editingUser}
                    minLength={editingUser ? undefined : 12}
                    maxLength={72}
                    value={form.password}
                    onChange={(e) => setForm({ ...form, password: e.target.value })}
                    className="w-full px-3 py-2 border border-slate-200 rounded-xl text-xs"
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Phone</label>
                  <input
                    value={form.phoneNumber}
                    onChange={(e) => setForm({ ...form, phoneNumber: e.target.value })}
                    className="w-full px-3 py-2 border border-slate-200 rounded-xl text-xs font-mono"
                  />
                </div>
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Assigned Role</label>
                  <select
                    required
                    value={form.roleName}
                    onChange={(e) => {
                      const nextRole = e.target.value;
                      if (form.departmentId && nextRole !== ROLE_DEPARTMENT_ADMIN && nextRole !== 'ROLE_ADMIN') {
                        setScopeChangeNotice('Changing the role will remove the department assignment from this form.');
                      }
                      setForm({ ...form, roleName: nextRole, departmentId: '' });
                    }}
                    className="w-full px-3 py-2 border border-slate-200 rounded-xl text-xs bg-white"
                  >
                    {roles.map((r) => (
                      <option key={r.name} value={r.name}>
                        {r.name.replace('ROLE_', '')}
                      </option>
                    ))}
                  </select>
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">
                    Institute / College {form.roleName === 'ROLE_SUPER_ADMIN' ? '(Optional)' : ''}
                  </label>
                  <select
                    required={form.roleName !== 'ROLE_SUPER_ADMIN'}
                    value={form.collegeId}
                    onChange={(e) => {
                      const nextCollegeId = e.target.value;
                      if (form.departmentId && nextCollegeId !== form.collegeId) {
                        setScopeChangeNotice('Changing college cleared the previous department selection. Choose a department belonging to the new college before saving.');
                      }
                      setForm({ ...form, collegeId: nextCollegeId, departmentId: '' });
                    }}
                    className="w-full px-3 py-2 border border-slate-200 rounded-xl text-xs bg-white"
                  >
                    <option value="">{form.roleName === 'ROLE_SUPER_ADMIN' ? 'All Institutions (Platform)' : 'Select institute'}</option>
                    {colleges.map((c) => (
                      <option key={c.id} value={String(c.id)}>
                        {c.code} — {c.name}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              {(form.roleName === 'ROLE_ADMIN' || form.roleName === ROLE_DEPARTMENT_ADMIN) && (
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">
                    Department Scope {form.roleName === ROLE_DEPARTMENT_ADMIN ? '(Required)' : '(Optional)'}
                  </label>
                  <select
                    required={form.roleName === ROLE_DEPARTMENT_ADMIN}
                    value={form.departmentId}
                    onChange={(e) => setForm({ ...form, departmentId: e.target.value })}
                    disabled={departmentsLoading || !form.collegeId || Boolean(departmentLoadError)}
                    className="w-full px-3 py-2 border border-slate-200 rounded-xl text-xs bg-white"
                  >
                    <option value="">{departmentsLoading ? 'Loading departments…' : 'Select department'}</option>
                    {departments.filter((department) => String(department.collegeId) === form.collegeId).map((d) => (
                      <option key={d.id} value={String(d.id)}>
                        {d.code} — {d.name}
                      </option>
                    ))}
                  </select>
                  {departmentLoadError && <p role="alert" className="mt-1.5 text-xs text-rose-700">{departmentLoadError}</p>}
                  {scopeChangeNotice && <p role="status" className="mt-1.5 text-xs text-amber-800">{scopeChangeNotice}</p>}
                  {form.departmentId && !departmentsLoading && !departmentLoadError && !departments.some((d) => String(d.id) === form.departmentId) && (
                    <p role="alert" className="mt-1.5 text-xs text-rose-700">The saved department is unavailable under this college. Choose a valid department before saving.</p>
                  )}
                </div>
              )}

              {scopeChangeNotice && form.roleName !== ROLE_DEPARTMENT_ADMIN && form.roleName !== 'ROLE_ADMIN' && (
                <p role="status" className="text-xs text-amber-800">{scopeChangeNotice}</p>
              )}

              {editingUser && (
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Account Status</label>
                  <select
                    value={form.status}
                    onChange={(e) => setForm({ ...form, status: e.target.value })}
                    className="w-full px-3 py-2 border border-slate-200 rounded-xl text-xs bg-white"
                  >
                    <option value="ACTIVE">ACTIVE</option>
                    <option value="INACTIVE">INACTIVE</option>
                    <option value="LOCKED">LOCKED</option>
                  </select>
                </div>
              )}

              <div className="pt-2 flex justify-end gap-2 border-t border-slate-100">
                <button
                  type="button"
                  onClick={() => setModalOpen(false)}
                  className="px-4 py-2 rounded-xl text-xs font-semibold text-slate-600 hover:bg-slate-100"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={saving}
                  className="px-4 py-2 bg-purple-600 hover:bg-purple-700 disabled:opacity-50 text-white rounded-xl text-xs font-bold"
                >
                  {saving ? 'Saving...' : editingUser ? 'Save Changes' : 'Create User'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      <ConfirmDialog
        isOpen={Boolean(deletingUser)}
        title="Remove User Account"
        message={`Remove user "@${deletingUser?.username || ''}" (${deletingUser?.email || ''}) and revoke their department assignments?`}
        confirmLabel="Remove User"
        isDestructive
        onConfirm={() => void handleDeleteConfirm()}
        onCancel={() => setDeletingUser(null)}
      />
    </div>
  );
}
