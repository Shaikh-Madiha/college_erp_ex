'use client';

import React, { useState, useEffect, useCallback } from 'react';
import { useRouter } from 'next/navigation';
import {
  Building2,
  Users,
  GraduationCap,
  PlusCircle,
  RefreshCw,
  UserCog,
  Layers,
  BookOpen,
  Eye,
  Pencil,
  Trash2,
  QrCode,
  X,
  CheckCircle2,
  AlertCircle,
  ShieldCheck,
} from 'lucide-react';
import apiClient from '@/lib/api';
import { useRealtimeRefresh } from '@/lib/realtime';
import StatCard from '@/components/shared/StatCard';
import DataTable, { Column } from '@/components/shared/DataTable';
import ConfirmDialog from '@/components/shared/ConfirmDialog';
import { Program, Section, Semester, Student, University } from '@/lib/types';
import {
  setActiveRole,
  ROLE_ADMIN,
  ROLE_DEPARTMENT_ADMIN,
  ROLE_FACULTY,
  ROLE_TENANT_ADMIN,
} from '@/lib/auth';

type OverviewTab = 'colleges' | 'tenantAdmins' | 'admins' | 'departmentAdmins' | 'faculty' | 'students';

interface PlatformSummary {
  totalColleges: number;
  totalTenantAdmins: number;
  totalAdmins: number;
  totalDepartmentAdmins: number;
  totalFaculty: number;
  totalStudents: number;
  totalDepartments: number;
}

const EMPTY_STUDENT_FORM = {
  collegeId: '',
  firstName: '',
  lastName: '',
  email: '',
  phoneNumber: '',
  rollNumber: '',
  gender: 'MALE',
  programId: '',
  currentSemester: 1,
  semesterId: '',
  sectionId: '',
  status: 'ACTIVE',
};

export default function SuperAdminDashboard() {
  const router = useRouter();
  const [activeTab, setActiveTab] = useState<OverviewTab>('colleges');
  const [summary, setSummary] = useState<PlatformSummary>({
    totalColleges: 0,
    totalTenantAdmins: 0,
    totalAdmins: 0,
    totalDepartmentAdmins: 0,
    totalFaculty: 0,
    totalStudents: 0,
    totalDepartments: 0,
  });
  const [colleges, setColleges] = useState<any[]>([]);
  const [universities, setUniversities] = useState<University[]>([]);
  const [selectedUniversityFilter, setSelectedUniversityFilter] = useState<string>('');
  const [modalUniversityId, setModalUniversityId] = useState<string>('');
  const [tenantAdmins, setTenantAdmins] = useState<any[]>([]);
  const [admins, setAdmins] = useState<any[]>([]);
  const [departmentAdmins, setDepartmentAdmins] = useState<any[]>([]);
  const [faculty, setFaculty] = useState<any[]>([]);
  const [students, setStudents] = useState<any[]>([]);
  const [loading, setLoading] = useState(true);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [feedback, setFeedback] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  // Student CRUD state
  const [studentModalOpen, setStudentModalOpen] = useState(false);
  const [editingStudent, setEditingStudent] = useState<Student | null>(null);
  const [viewingStudent, setViewingStudent] = useState<Student | null>(null);
  const [deletingStudent, setDeletingStudent] = useState<any | null>(null);
  const [studentForm, setStudentForm] = useState(EMPTY_STUDENT_FORM);
  const [programs, setPrograms] = useState<Program[]>([]);
  const [semesters, setSemesters] = useState<Semester[]>([]);
  const [sections, setSections] = useState<Section[]>([]);
  const [modalLoading, setModalLoading] = useState(false);
  const [studentSubmitting, setStudentSubmitting] = useState(false);
  const [modalMsg, setModalMsg] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  const fetchOverview = useCallback(async () => {
    setLoading(true);
    setErrorMsg(null);
    try {
      const [res, uniRes] = await Promise.all([
        apiClient.get('/api/v1/dashboard/platform-overview'),
        apiClient.get('/api/v1/universities').catch(() => null),
      ]);
      if (Array.isArray(uniRes?.data?.data)) {
        setUniversities(uniRes.data.data);
      }
      const data = res?.data?.data;
      if (data) {
        setSummary(data.summary || {
          totalColleges: 0,
          totalTenantAdmins: 0,
          totalAdmins: 0,
          totalDepartmentAdmins: 0,
          totalFaculty: 0,
          totalStudents: 0,
          totalDepartments: 0,
        });
        setColleges(Array.isArray(data.colleges) ? data.colleges : []);
        setTenantAdmins(Array.isArray(data.tenantAdmins) ? data.tenantAdmins : []);
        setAdmins(Array.isArray(data.admins) ? data.admins : []);
        setDepartmentAdmins(Array.isArray(data.departmentAdmins) ? data.departmentAdmins : []);
        setFaculty(Array.isArray(data.faculty) ? data.faculty : []);
        setStudents(Array.isArray(data.students) ? data.students : []);
      }
    } catch (err: any) {
      setErrorMsg(err?.response?.data?.message || 'Failed to load platform overview.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void fetchOverview();
  }, [fetchOverview]);

  useRealtimeRefresh('*', () => {
    void fetchOverview();
  });

  // Cascade College -> Programs -> Semesters -> Sections for Student modal
  useEffect(() => {
    setPrograms([]);
    if (!studentModalOpen || !studentForm.collegeId) return;
    apiClient
      .get('/api/v1/programs', { params: { collegeId: Number(studentForm.collegeId), page: 0, size: 100 } })
      .then((res) => setPrograms(res.data?.data?.content || []))
      .catch(() => setPrograms([]));
  }, [studentModalOpen, studentForm.collegeId]);

  useEffect(() => {
    setSemesters([]);
    if (!studentModalOpen || !studentForm.programId) return;
    apiClient
      .get('/api/v1/semesters', { params: { programId: Number(studentForm.programId), page: 0, size: 100 } })
      .then((res) => {
        const list: Semester[] = res.data?.data?.content || [];
        setSemesters(list);
        if (editingStudent) {
          const matched = list.find((s) => s.semesterNumber === editingStudent.currentSemester);
          if (matched) {
            setStudentForm((prev) => (prev.semesterId ? prev : { ...prev, semesterId: String(matched.id) }));
          }
        }
      })
      .catch(() => setSemesters([]));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [studentModalOpen, studentForm.programId]);

  useEffect(() => {
    setSections([]);
    if (!studentModalOpen || !studentForm.semesterId) return;
    apiClient
      .get('/api/v1/sections', { params: { semesterId: Number(studentForm.semesterId), page: 0, size: 100 } })
      .then((res) => setSections(res.data?.data?.content || []))
      .catch(() => setSections([]));
  }, [studentModalOpen, studentForm.semesterId]);

  const jumpToPortal = (role: string, path: string) => {
    setActiveRole(role);
    router.push(path);
  };

  const openCreateStudent = () => {
    setEditingStudent(null);
    setModalMsg(null);
    setModalUniversityId('');
    setStudentForm({
      ...EMPTY_STUDENT_FORM,
      collegeId: colleges[0]?.id ? String(colleges[0].id) : '',
    });
    setStudentModalOpen(true);
  };

  const openViewStudent = async (row: any) => {
    setFeedback(null);
    try {
      const res = await apiClient.get(`/api/v1/students/${row.publicId}`);
      if (res.data?.data) {
        setViewingStudent(res.data.data);
      }
    } catch (err: any) {
      setFeedback({ type: 'error', text: err.response?.data?.message || 'Failed to load student details.' });
    }
  };

  const openEditStudent = async (row: any) => {
    setModalMsg(null);
    setModalLoading(true);
    setStudentModalOpen(true);
    try {
      const res = await apiClient.get(`/api/v1/students/${row.publicId}`);
      const s: Student = res.data?.data;
      if (!s) throw new Error('Student profile not found');
      setEditingStudent(s);
      setStudentForm({
        collegeId: s.collegeId ? String(s.collegeId) : '',
        firstName: s.firstName || '',
        lastName: s.lastName || '',
        email: s.email || '',
        phoneNumber: s.phoneNumber || '',
        rollNumber: s.rollNumber || '',
        gender: s.gender || 'MALE',
        programId: s.programId ? String(s.programId) : '',
        currentSemester: s.currentSemester || 1,
        semesterId: '',
        sectionId: s.sectionId ? String(s.sectionId) : '',
        status: s.status || 'ACTIVE',
      });
    } catch (err: any) {
      setModalMsg({ type: 'error', text: err.response?.data?.message || err.message || 'Failed to load student.' });
    } finally {
      setModalLoading(false);
    }
  };

  const handleSaveStudent = async (e: React.FormEvent) => {
    e.preventDefault();
    setStudentSubmitting(true);
    setModalMsg(null);
    try {
      const selectedSemester = semesters.find((s) => String(s.id) === studentForm.semesterId);
      const payload = {
        collegeId: Number(studentForm.collegeId),
        programId: Number(studentForm.programId),
        currentSemester: selectedSemester?.semesterNumber || studentForm.currentSemester || 1,
        sectionId: studentForm.sectionId ? Number(studentForm.sectionId) : undefined,
        academicYearId: selectedSemester?.academicYearId || editingStudent?.academicYearId,
        firstName: studentForm.firstName.trim(),
        lastName: studentForm.lastName.trim(),
        email: studentForm.email.trim(),
        phoneNumber: studentForm.phoneNumber.trim(),
        rollNumber: studentForm.rollNumber.trim() || undefined,
        gender: studentForm.gender,
        status: studentForm.status,
        ...(editingStudent ? {} : { admissionDate: new Date().toISOString().split('T')[0] }),
      };

      const res = editingStudent
        ? await apiClient.put(`/api/v1/students/${editingStudent.publicId}`, payload)
        : await apiClient.post('/api/v1/students', payload);

      if (!res.data?.success || !res.data?.data) {
        throw new Error(res.data?.message || 'Student save failed');
      }

      setFeedback({
        type: 'success',
        text: editingStudent
          ? `Student "${studentForm.firstName}" updated successfully.`
          : `Student "${studentForm.firstName}" admitted successfully.`,
      });
      setStudentModalOpen(false);
      setEditingStudent(null);
      setStudentForm(EMPTY_STUDENT_FORM);
      await fetchOverview();
    } catch (err: any) {
      setModalMsg({ type: 'error', text: err.response?.data?.message || err.message || 'Failed to save student.' });
    } finally {
      setStudentSubmitting(false);
    }
  };

  const handleDeleteStudentConfirm = async () => {
    if (!deletingStudent?.publicId) return;
    const target = deletingStudent;
    setDeletingStudent(null);
    setFeedback(null);
    try {
      await apiClient.delete(`/api/v1/students/${target.publicId}`);
      setFeedback({
        type: 'success',
        text: `Student "${target.name}" (${target.enrolmentNo}) removed.`,
      });
      await fetchOverview();
    } catch (err: any) {
      setFeedback({ type: 'error', text: err.response?.data?.message || 'Failed to remove student.' });
    }
  };

  const collegeColumns: Column<any>[] = [
    {
      header: 'Institution',
      accessor: (row) => (
        <div className="flex items-center gap-2">
          <div className="w-8 h-8 rounded-lg bg-purple-50 text-purple-700 flex items-center justify-center font-bold text-xs">
            {row.name?.[0] || 'C'}
          </div>
          <div>
            <div className="font-bold text-slate-900">{row.name}</div>
            <div className="text-[11px] font-mono text-slate-500">
              Code: {row.code} · Tenant: {row.tenantId || 'default'}
              {row.universityCode ? ` · ${row.universityCode}` : ''}
            </div>
          </div>
        </div>
      ),
    },
    {
      header: 'Connected Hierarchy Counts',
      accessor: (row) => (
        <div className="flex flex-wrap gap-1.5 text-[11px] font-mono">
          <span className="px-2 py-0.5 rounded bg-slate-100 text-slate-700">
            Depts: {row.departmentsCount ?? 0}
          </span>
          <span className="px-2 py-0.5 rounded bg-emerald-50 text-emerald-700">
            Faculty: {row.facultyCount ?? 0}
          </span>
          <span className="px-2 py-0.5 rounded bg-sky-50 text-sky-700">
            Students: {row.studentsCount ?? 0}
          </span>
        </div>
      ),
    },
    {
      header: 'Contact Email',
      accessor: (row) => <span className="text-slate-600 text-xs font-mono">{row.email || '—'}</span>,
    },
  ];

  const userColumns: Column<any>[] = [
    {
      header: 'User',
      accessor: (row) => (
        <div>
          <div className="font-bold text-slate-900">{row.name || row.username}</div>
          <div className="text-[11px] font-mono text-slate-500">@{row.username}</div>
        </div>
      ),
    },
    {
      header: 'Institution',
      accessor: (row) => <span className="text-xs font-semibold text-slate-700">{row.collegeName || 'All'}</span>,
    },
    {
      header: 'Email',
      accessor: (row) => <span className="text-xs font-mono text-slate-600">{row.email}</span>,
    },
    {
      header: 'Status',
      accessor: (row) => (
        <span className="px-2 py-0.5 rounded-full text-[10px] font-bold bg-emerald-50 text-emerald-700 border border-emerald-200">
          {row.status || 'ACTIVE'}
        </span>
      ),
    },
  ];

  const facultyColumns: Column<any>[] = [
    {
      header: 'Faculty Member',
      accessor: (row) => (
        <div>
          <div className="font-bold text-slate-900">{row.name}</div>
          <div className="text-[11px] font-mono text-slate-500">{row.employeeId}</div>
        </div>
      ),
    },
    {
      header: 'Institution & Department',
      accessor: (row) => (
        <div>
          <div className="text-xs font-semibold text-slate-800">{row.collegeName || '—'}</div>
          <div className="text-[11px] text-slate-500">{row.departmentName || '—'} · {row.designation || 'Faculty'}</div>
        </div>
      ),
    },
    {
      header: 'Email',
      accessor: (row) => <span className="text-xs font-mono text-slate-600">{row.email}</span>,
    },
    {
      header: 'Status',
      accessor: (row) => (
        <span className="px-2 py-0.5 rounded-full text-[10px] font-bold bg-emerald-50 text-emerald-700 border border-emerald-200">
          {row.status || 'ACTIVE'}
        </span>
      ),
    },
  ];

  const studentColumns: Column<any>[] = [
    {
      header: 'Student',
      accessor: (row) => (
        <div>
          <div className="font-bold text-slate-900">{row.name}</div>
          <div className="text-[11px] font-mono text-slate-500">
            {row.enrolmentNo} {row.rollNumber ? `· Roll ${row.rollNumber}` : ''}
          </div>
        </div>
      ),
    },
    {
      header: 'Institution & Cohort',
      accessor: (row) => (
        <div>
          <div className="text-xs font-semibold text-slate-800">{row.collegeName || '—'}</div>
          <div className="text-[11px] text-slate-500">
            {row.programName || '—'} · Sem {row.currentSemester || 1} {row.sectionName ? `(${row.sectionName})` : ''}
          </div>
        </div>
      ),
    },
    {
      header: 'Email',
      accessor: (row) => <span className="text-xs font-mono text-slate-600">{row.email || '—'}</span>,
    },
    {
      header: 'Status',
      accessor: (row) => (
        <span className="px-2 py-0.5 rounded-full text-[10px] font-bold bg-sky-50 text-sky-700 border border-sky-200">
          {row.status || 'ACTIVE'}
        </span>
      ),
    },
  ];

  return (
    <div className="erp-page space-y-6">
      {/* Header */}
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
        <div>
          <div className="flex items-center gap-2 text-xs font-semibold text-blue-700 uppercase tracking-[0.08em]">
            <span>Platform Administration</span>
            <span>•</span>
            <span className="text-slate-400">Full Access Across All Entities</span>
          </div>
          <h1 className="text-2xl sm:text-[30px] font-bold text-slate-900 tracking-tight mt-1">
            Platform overview
          </h1>
          <p className="text-sm text-slate-500 mt-1">
            Manage institutions, administrators, faculty, and students across the platform.
          </p>
        </div>

        <div className="flex items-center gap-2">
          <button
            onClick={() => void fetchOverview()}
            className="erp-button px-3 border border-slate-200 bg-white hover:bg-slate-50 text-slate-700 text-xs font-semibold flex items-center gap-1.5 transition-colors"
          >
            <RefreshCw className="w-3.5 h-3.5" />
            <span>Refresh</span>
          </button>
          <button
            onClick={() => router.push('/super-admin/users')}
            className="erp-button px-3.5 bg-[#243b5b] hover:bg-[#1b2d47] text-white text-xs font-semibold flex items-center gap-1.5 transition-all"
          >
            <UserCog className="w-4 h-4" />
            <span>Users &amp; Roles</span>
          </button>
          <button
            onClick={() => router.push('/super-admin/tenants')}
            className="erp-button px-3.5 bg-blue-700 hover:bg-blue-800 text-white text-xs font-semibold flex items-center gap-1.5 transition-all"
          >
            <PlusCircle className="w-4 h-4" />
            <span>Provision Institution</span>
          </button>
        </div>
      </div>

      {errorMsg && (
        <div className="p-3.5 rounded-xl bg-rose-50 text-rose-800 border border-rose-200 text-xs">
          {errorMsg}
        </div>
      )}

      {feedback && (
        <div
          className={`p-3 rounded-xl text-xs flex items-center justify-between border ${
            feedback.type === 'success'
              ? 'bg-emerald-50 text-emerald-800 border-emerald-200'
              : 'bg-rose-50 text-rose-800 border-rose-200'
          }`}
        >
          <div className="flex items-center gap-2">
            {feedback.type === 'success' ? (
              <CheckCircle2 className="w-4 h-4 text-emerald-600" />
            ) : (
              <AlertCircle className="w-4 h-4 text-rose-600" />
            )}
            <span>{feedback.text}</span>
          </div>
          <button onClick={() => setFeedback(null)} className="opacity-70 hover:opacity-100">
            <X className="w-3.5 h-3.5" />
          </button>
        </div>
      )}

      <div className="flex items-center gap-2 text-xs text-slate-500">
        <ShieldCheck className="h-3.5 w-3.5 text-slate-400" />
        Platform-wide view of institutions, administrators, faculty, and students
      </div>

      {/* KPI Stat Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-6 gap-4">
        <StatCard
          title="Colleges"
          value={summary.totalColleges}
          subtitle={`${universities.length} universities master`}
          icon={Building2}
          color="purple"
          onClick={() => setActiveTab('colleges')}
        />
        <StatCard
          title="Departments"
          value={summary.totalDepartments}
          subtitle="Across all colleges"
          icon={Layers}
          color="sky"
          onClick={() => router.push('/admin/departments')}
        />
        <StatCard
          title="Tenant Admins"
          value={summary.totalTenantAdmins}
          subtitle="Institution owners"
          icon={UserCog}
          color="indigo"
          onClick={() => setActiveTab('tenantAdmins')}
        />
        <StatCard
          title="College Admins"
          value={summary.totalAdmins}
          subtitle="College-wide administrators"
          icon={Users}
          color="sky"
          onClick={() => setActiveTab('admins')}
        />
        <StatCard
          title="Department Admins"
          value={summary.totalDepartmentAdmins}
          subtitle="Department-scoped administrators"
          icon={ShieldCheck}
          color="indigo"
          onClick={() => setActiveTab('departmentAdmins')}
        />
        <StatCard
          title="Faculty"
          value={summary.totalFaculty}
          subtitle="Teaching staff"
          icon={BookOpen}
          color="emerald"
          onClick={() => setActiveTab('faculty')}
        />
        <StatCard
          title="Students"
          value={summary.totalStudents}
          subtitle="Click to manage students"
          icon={GraduationCap}
          color="amber"
          onClick={() => setActiveTab('students')}
        />
      </div>

      {/* Connected Entity Tabs */}
      <div className="space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-2 border-b border-slate-200 pb-2">
          <div className="flex flex-wrap items-center gap-2">
            {[
              { key: 'colleges' as const, label: `Colleges (${colleges.length})`, icon: Building2 },
              { key: 'tenantAdmins' as const, label: `Tenant Admins (${tenantAdmins.length})`, icon: UserCog },
              { key: 'admins' as const, label: `College Admins (${admins.length})`, icon: Users },
              { key: 'departmentAdmins' as const, label: `Department Admins (${departmentAdmins.length})`, icon: ShieldCheck },
              { key: 'faculty' as const, label: `Faculty (${faculty.length})`, icon: BookOpen },
              { key: 'students' as const, label: `Students (${students.length})`, icon: GraduationCap },
            ].map((tab) => {
              const Icon = tab.icon;
              const active = activeTab === tab.key;
              return (
                <button
                  key={tab.key}
                  type="button"
                  onClick={() => setActiveTab(tab.key)}
                  className={`px-3.5 py-2 rounded-xl text-xs font-bold flex items-center gap-1.5 transition-all ${
                    active
                      ? 'bg-[#243b5b] text-white shadow-sm'
                      : 'bg-white border border-slate-200 text-slate-600 hover:bg-slate-50'
                  }`}
                >
                  <Icon className="w-3.5 h-3.5" />
                  <span>{tab.label}</span>
                </button>
              );
            })}
          </div>

          {activeTab === 'students' && (
            <button
              type="button"
              onClick={openCreateStudent}
              className="px-4 py-2 rounded-xl bg-amber-600 hover:bg-amber-700 text-white text-xs font-bold shadow-sm shadow-amber-600/20 flex items-center gap-1.5 transition-all"
            >
              <PlusCircle className="w-4 h-4" />
              <span>Add Student</span>
            </button>
          )}
        </div>

        {activeTab === 'colleges' && (
          <div className="space-y-3">
            <div className="flex flex-wrap items-center gap-3 bg-white p-3 rounded-2xl border border-slate-200">
              <label className="text-xs font-semibold text-slate-600">Filter by University:</label>
              <select
                value={selectedUniversityFilter}
                onChange={(e) => setSelectedUniversityFilter(e.target.value)}
                className="px-3 py-1.5 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
              >
                <option value="">All Universities</option>
                {universities.map((u) => (
                  <option key={u.id} value={String(u.id)}>
                    {u.universityCode} — {u.universityName}
                  </option>
                ))}
                <option value="UNAFFILIATED">Unaffiliated</option>
              </select>
            </div>
            <DataTable
              columns={collegeColumns}
              data={colleges.filter((c) => {
                if (!selectedUniversityFilter) return true;
                if (selectedUniversityFilter === 'UNAFFILIATED') return c.universityId == null;
                return c.universityId === Number(selectedUniversityFilter);
              })}
              loading={loading}
              searchPlaceholder="Search colleges..."
              emptyMessage="No colleges provisioned yet."
              actions={() => (
                <button
                  onClick={() => jumpToPortal(ROLE_TENANT_ADMIN, '/tenant-admin')}
                  className="text-xs font-semibold text-purple-600 hover:text-purple-700"
                >
                  Manage &rarr;
                </button>
              )}
            />
          </div>
        )}

        {activeTab === 'tenantAdmins' && (
          <DataTable
            columns={userColumns}
            data={tenantAdmins}
            loading={loading}
            searchPlaceholder="Search tenant admins..."
            emptyMessage="No tenant admin accounts found."
            actions={() => (
              <button
                onClick={() => router.push('/super-admin/users')}
                className="text-xs font-semibold text-indigo-600 hover:text-indigo-700"
              >
                Manage Users &rarr;
              </button>
            )}
          />
        )}

        {activeTab === 'admins' && (
          <DataTable
            columns={userColumns}
            data={admins}
            loading={loading}
            searchPlaceholder="Search college admins..."
            emptyMessage="No college admin accounts found."
            actions={() => (
              <button
                onClick={() => jumpToPortal(ROLE_ADMIN, '/admin')}
                className="text-xs font-semibold text-sky-600 hover:text-sky-700"
              >
                Open Portal &rarr;
              </button>
            )}
          />
        )}

        {activeTab === 'departmentAdmins' && (
          <DataTable
            columns={userColumns}
            data={departmentAdmins}
            loading={loading}
            searchPlaceholder="Search department admins..."
            emptyMessage="No department admin accounts found."
            actions={() => (
              <button
                onClick={() => {
                  setActiveRole(ROLE_DEPARTMENT_ADMIN);
                  router.push('/admin');
                }}
                className="text-xs font-semibold text-indigo-600 hover:text-indigo-700"
              >
                Open Portal &rarr;
              </button>
            )}
          />
        )}

        {activeTab === 'faculty' && (
          <DataTable
            columns={facultyColumns}
            data={faculty}
            loading={loading}
            searchPlaceholder="Search faculty by name, employee ID, or college..."
            emptyMessage="No faculty records found."
            actions={() => (
              <button
                onClick={() => jumpToPortal(ROLE_FACULTY, '/faculty')}
                className="text-xs font-semibold text-emerald-600 hover:text-emerald-700"
              >
                Open Portal &rarr;
              </button>
            )}
          />
        )}

        {activeTab === 'students' && (
          <DataTable
            columns={studentColumns}
            data={students}
            loading={loading}
            searchPlaceholder="Search students by name, enrolment no, or college..."
            emptyMessage="No student records found."
            actions={(row) => (
              <div className="inline-flex items-center gap-1.5">
                <button
                  type="button"
                  title="View student"
                  onClick={() => void openViewStudent(row)}
                  className="p-1.5 rounded-lg border border-slate-200 text-slate-600 hover:bg-sky-50 hover:text-sky-700 transition-colors"
                >
                  <Eye className="w-3.5 h-3.5" />
                </button>
                <button
                  type="button"
                  title="Edit student"
                  onClick={() => void openEditStudent(row)}
                  className="p-1.5 rounded-lg border border-slate-200 text-slate-600 hover:bg-amber-50 hover:text-amber-700 transition-colors"
                >
                  <Pencil className="w-3.5 h-3.5" />
                </button>
                <button
                  type="button"
                  title="Remove student"
                  onClick={() => setDeletingStudent(row)}
                  className="p-1.5 rounded-lg border border-slate-200 text-slate-600 hover:bg-rose-50 hover:text-rose-700 transition-colors"
                >
                  <Trash2 className="w-3.5 h-3.5" />
                </button>
                <button
                  type="button"
                  title="View QR ID"
                  onClick={() => router.push(`/verify/student/${row.publicId}`)}
                  className="p-1.5 rounded-lg border border-slate-200 text-slate-600 hover:bg-purple-50 hover:text-purple-700 transition-colors"
                >
                  <QrCode className="w-3.5 h-3.5" />
                </button>
              </div>
            )}
          />
        )}
      </div>

      {/* View Student Modal */}
      {viewingStudent && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/60 backdrop-blur-xs">
          <div className="w-full max-w-md bg-white rounded-2xl shadow-2xl border border-slate-200 overflow-hidden">
            <div className="p-4 border-b border-slate-100 flex items-center justify-between bg-slate-50">
              <h3 className="text-sm font-bold text-slate-900">Student Profile</h3>
              <button onClick={() => setViewingStudent(null)} className="text-slate-400 hover:text-slate-600">
                <X className="w-4 h-4" />
              </button>
            </div>
            <div className="p-5 space-y-3 text-xs">
              <div>
                <div className="text-base font-extrabold text-slate-900">
                  {viewingStudent.firstName} {viewingStudent.lastName}
                </div>
                <div className="font-mono text-sky-700 font-bold">{viewingStudent.enrolmentNo}</div>
              </div>
              <div className="grid grid-cols-2 gap-3 pt-2 border-t border-slate-100">
                <div>
                  <span className="text-[10px] uppercase font-bold text-slate-400 block">Institution</span>
                  <span className="font-semibold text-slate-800">{viewingStudent.collegeName || '—'}</span>
                </div>
                <div>
                  <span className="text-[10px] uppercase font-bold text-slate-400 block">Status</span>
                  <span className="font-bold text-slate-800">{viewingStudent.status}</span>
                </div>
                <div>
                  <span className="text-[10px] uppercase font-bold text-slate-400 block">Email</span>
                  <span className="font-mono text-slate-800 break-all">{viewingStudent.email}</span>
                </div>
                <div>
                  <span className="text-[10px] uppercase font-bold text-slate-400 block">Phone</span>
                  <span className="font-mono text-slate-800">{viewingStudent.phoneNumber || '—'}</span>
                </div>
                <div>
                  <span className="text-[10px] uppercase font-bold text-slate-400 block">Program</span>
                  <span className="font-semibold text-slate-800">{viewingStudent.programName || '—'}</span>
                </div>
                <div>
                  <span className="text-[10px] uppercase font-bold text-slate-400 block">Semester / Section</span>
                  <span className="font-semibold text-slate-800">
                    Sem {viewingStudent.currentSemester} ({viewingStudent.sectionName || '—'})
                  </span>
                </div>
                <div>
                  <span className="text-[10px] uppercase font-bold text-slate-400 block">Roll Number</span>
                  <span className="font-mono text-slate-800">{viewingStudent.rollNumber || '—'}</span>
                </div>
                <div>
                  <span className="text-[10px] uppercase font-bold text-slate-400 block">Gender</span>
                  <span className="text-slate-800">{viewingStudent.gender || '—'}</span>
                </div>
              </div>
              <div className="pt-3 flex justify-end gap-2 border-t border-slate-100">
                <button
                  type="button"
                  onClick={() => router.push(`/verify/student/${viewingStudent.publicId}`)}
                  className="px-3.5 py-2 rounded-xl bg-purple-50 hover:bg-purple-100 text-purple-800 font-bold"
                >
                  View QR ID
                </button>
                <button
                  type="button"
                  onClick={() => {
                    const target = viewingStudent;
                    setViewingStudent(null);
                    void openEditStudent(target);
                  }}
                  className="px-3.5 py-2 rounded-xl bg-amber-50 hover:bg-amber-100 text-amber-800 font-bold"
                >
                  Edit Student
                </button>
                <button
                  type="button"
                  onClick={() => setViewingStudent(null)}
                  className="px-3.5 py-2 rounded-xl bg-slate-900 hover:bg-slate-800 text-white font-bold"
                >
                  Close
                </button>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* Create / Edit Student Modal */}
      {studentModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/60 backdrop-blur-xs">
          <div className="w-full max-w-md bg-white rounded-2xl shadow-2xl border border-slate-200 overflow-hidden">
            <div className="p-4 border-b border-slate-100 flex items-center justify-between bg-slate-50">
              <h3 className="text-sm font-bold text-slate-900">
                {editingStudent ? `Edit Student (${editingStudent.enrolmentNo})` : 'Add New Student'}
              </h3>
              <button
                onClick={() => {
                  setStudentModalOpen(false);
                  setEditingStudent(null);
                }}
                className="text-slate-400 hover:text-slate-600"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            {modalLoading ? (
              <div className="p-8 text-center text-xs text-slate-500">Loading student profile...</div>
            ) : (
              <form onSubmit={handleSaveStudent} className="p-5 space-y-3.5">
                {modalMsg && (
                  <div className="p-2.5 rounded-xl text-xs flex items-center gap-2 bg-rose-50 text-rose-800 border border-rose-200">
                    <AlertCircle className="w-4 h-4 flex-shrink-0" />
                    <span>{modalMsg.text}</span>
                  </div>
                )}

                {!editingStudent && (
                  <div>
                    <label className="block text-xs font-semibold text-slate-700 mb-1">University</label>
                    <select
                      value={modalUniversityId}
                      onChange={(e) => {
                        setModalUniversityId(e.target.value);
                        setStudentForm({
                          ...studentForm,
                          collegeId: '',
                          programId: '',
                          semesterId: '',
                          sectionId: '',
                        });
                      }}
                      className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                    >
                      <option value="">All Universities</option>
                      {universities.map((u) => (
                        <option key={u.id} value={String(u.id)}>
                          {u.universityName} ({u.universityCode})
                        </option>
                      ))}
                      <option value="UNAFFILIATED">Other / Unaffiliated</option>
                    </select>
                  </div>
                )}

                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Institution / College</label>
                  <select
                    required
                    disabled={Boolean(editingStudent)}
                    value={studentForm.collegeId}
                    onChange={(e) =>
                      setStudentForm({
                        ...studentForm,
                        collegeId: e.target.value,
                        programId: '',
                        semesterId: '',
                        sectionId: '',
                      })
                    }
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800 disabled:bg-slate-50"
                  >
                    <option value="">Select institution</option>
                    {colleges
                      .filter((c) => {
                        if (!modalUniversityId) return true;
                        if (modalUniversityId === 'UNAFFILIATED') return c.universityId == null;
                        return c.universityId === Number(modalUniversityId);
                      })
                      .map((c) => (
                        <option key={c.id} value={c.id}>
                          {c.code} · {c.name}
                        </option>
                      ))}
                  </select>
                </div>

                <div className="grid grid-cols-2 gap-3">
                  <div>
                    <label className="block text-xs font-semibold text-slate-700 mb-1">First Name</label>
                    <input
                      type="text"
                      required
                      value={studentForm.firstName}
                      onChange={(e) => setStudentForm({ ...studentForm, firstName: e.target.value })}
                      placeholder="Aditya"
                      className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-semibold text-slate-700 mb-1">Last Name</label>
                    <input
                      type="text"
                      value={studentForm.lastName}
                      onChange={(e) => setStudentForm({ ...studentForm, lastName: e.target.value })}
                      placeholder="Gupta"
                      className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                    />
                  </div>
                </div>

                <div className="grid grid-cols-2 gap-3">
                  <div>
                    <label className="block text-xs font-semibold text-slate-700 mb-1">Email</label>
                    <input
                      type="email"
                      required
                      value={studentForm.email}
                      onChange={(e) => setStudentForm({ ...studentForm, email: e.target.value })}
                      placeholder="student@college.erp"
                      className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800 font-mono"
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-semibold text-slate-700 mb-1">Phone</label>
                    <input
                      type="tel"
                      value={studentForm.phoneNumber}
                      onChange={(e) => setStudentForm({ ...studentForm, phoneNumber: e.target.value })}
                      placeholder="+91-9876543210"
                      className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800 font-mono"
                    />
                  </div>
                </div>

                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Program</label>
                  <select
                    required
                    disabled={!studentForm.collegeId}
                    value={studentForm.programId}
                    onChange={(e) =>
                      setStudentForm({ ...studentForm, programId: e.target.value, semesterId: '', sectionId: '' })
                    }
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800 disabled:bg-slate-50"
                  >
                    <option value="">Select program</option>
                    {programs.map((program) => (
                      <option key={program.id} value={program.id}>
                        {program.code} · {program.name}
                      </option>
                    ))}
                  </select>
                </div>

                <div className="grid grid-cols-2 gap-3">
                  <div>
                    <label className="block text-xs font-semibold text-slate-700 mb-1">Semester</label>
                    <select
                      value={studentForm.semesterId}
                      disabled={!studentForm.programId}
                      onChange={(e) => {
                        const sem = semesters.find((item) => String(item.id) === e.target.value);
                        setStudentForm({
                          ...studentForm,
                          semesterId: e.target.value,
                          currentSemester: sem?.semesterNumber || 1,
                          sectionId: '',
                        });
                      }}
                      className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800 disabled:bg-slate-50"
                    >
                      <option value="">Select semester</option>
                      {semesters.map((semester) => (
                        <option key={semester.id} value={semester.id}>
                          Semester {semester.semesterNumber}
                        </option>
                      ))}
                    </select>
                  </div>
                  <div>
                    <label className="block text-xs font-semibold text-slate-700 mb-1">Section</label>
                    <select
                      value={studentForm.sectionId}
                      disabled={!studentForm.semesterId}
                      onChange={(e) => setStudentForm({ ...studentForm, sectionId: e.target.value })}
                      className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800 disabled:bg-slate-50"
                    >
                      <option value="">Select section</option>
                      {sections.map((section) => (
                        <option key={section.id} value={section.id}>
                          {section.name}
                        </option>
                      ))}
                    </select>
                  </div>
                </div>

                <div className="grid grid-cols-2 gap-3">
                  <div>
                    <label className="block text-xs font-semibold text-slate-700 mb-1">Roll Number</label>
                    <input
                      type="text"
                      value={studentForm.rollNumber}
                      onChange={(e) => setStudentForm({ ...studentForm, rollNumber: e.target.value })}
                      placeholder="Optional"
                      className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800 font-mono"
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-semibold text-slate-700 mb-1">Gender</label>
                    <select
                      value={studentForm.gender}
                      onChange={(e) => setStudentForm({ ...studentForm, gender: e.target.value })}
                      className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                    >
                      <option value="MALE">Male</option>
                      <option value="FEMALE">Female</option>
                      <option value="OTHER">Other</option>
                    </select>
                  </div>
                </div>

                {editingStudent && (
                  <div>
                    <label className="block text-xs font-semibold text-slate-700 mb-1">Status</label>
                    <select
                      value={studentForm.status}
                      onChange={(e) => setStudentForm({ ...studentForm, status: e.target.value })}
                      className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                    >
                      <option value="ACTIVE">ACTIVE</option>
                      <option value="INACTIVE">INACTIVE</option>
                      <option value="GRADUATED">GRADUATED</option>
                      <option value="SUSPENDED">SUSPENDED</option>
                    </select>
                  </div>
                )}

                <div className="pt-2 flex justify-end gap-2 border-t border-slate-100">
                  <button
                    type="button"
                    onClick={() => {
                      setStudentModalOpen(false);
                      setEditingStudent(null);
                    }}
                    className="px-4 py-2 rounded-xl text-xs font-semibold text-slate-600 hover:bg-slate-100"
                  >
                    Cancel
                  </button>
                  <button
                    type="submit"
                    disabled={studentSubmitting}
                    className="px-4 py-2 bg-amber-600 hover:bg-amber-700 disabled:opacity-50 text-white rounded-xl text-xs font-bold"
                  >
                    {studentSubmitting ? 'Saving...' : editingStudent ? 'Save Changes' : 'Add Student'}
                  </button>
                </div>
              </form>
            )}
          </div>
        </div>
      )}

      <ConfirmDialog
        isOpen={Boolean(deletingStudent)}
        title="Remove Student"
        message={`Remove student "${deletingStudent?.name || ''}" (${deletingStudent?.enrolmentNo || ''})?`}
        confirmLabel="Remove Student"
        isDestructive
        onConfirm={() => void handleDeleteStudentConfirm()}
        onCancel={() => setDeletingStudent(null)}
      />
    </div>
  );
}
