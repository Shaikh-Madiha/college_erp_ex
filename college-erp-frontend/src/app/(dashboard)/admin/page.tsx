'use client';

import React, { useState, useEffect } from 'react';
import { useRouter } from 'next/navigation';
import {
  Building2,
  Users,
  GraduationCap,
  Layers,
  ArrowRight,
  PlusCircle,
  BookOpen,
  CalendarCheck,
  CheckCircle2,
  RefreshCw
} from 'lucide-react';
import apiClient from '@/lib/api';
import { useRealtimeRefresh } from '@/lib/realtime';
import StatCard from '@/components/shared/StatCard';
import { getActiveRole, getStoredUser, ROLE_DEPARTMENT_ADMIN } from '@/lib/auth';

export default function AdminDashboard() {
  const router = useRouter();
  const [stats, setStats] = useState({
    totalFaculty: 0,
    totalStudents: 0,
    totalSections: 0,
    totalDepartments: 0,
    attendanceRate: 0,
    collegeCode: 'INST',
  });
  const [statsError, setStatsError] = useState<string | null>(null);
  const [isDepartmentAdmin, setIsDepartmentAdmin] = useState(false);

  const fetchStats = async () => {
    setStatsError(null);
    try {
      const departmentAdminRequest = getActiveRole() === ROLE_DEPARTMENT_ADMIN;
      const user = getStoredUser();
      const params = user?.collegeId ? { collegeId: user.collegeId } : {};
      const [tenantRes, dashRes, secRes] = await Promise.all([
        apiClient.get('/api/v1/tenant-admin/stats', { params }).catch(() => null),
        apiClient.get('/api/v1/dashboard/stats', { params }).catch(() => null),
        departmentAdminRequest ? Promise.resolve(null) : apiClient.get('/api/v1/sections', { params: { ...params, size: 1 } }).catch(() => null),
      ]);

      if (!dashRes?.data?.success && !tenantRes?.data?.success) {
        throw new Error(dashRes?.data?.message || tenantRes?.data?.message || 'Dashboard statistics are unavailable.');
      }
      setStats((prev) => ({
        ...prev,
        totalFaculty: dashRes?.data?.data?.totalFaculty ?? tenantRes?.data?.data?.selectedCollegeFaculty ?? tenantRes?.data?.data?.totalFaculty ?? 0,
        totalStudents: dashRes?.data?.data?.totalStudents ?? tenantRes?.data?.data?.selectedCollegeStudents ?? tenantRes?.data?.data?.totalStudents ?? 0,
        totalDepartments: dashRes?.data?.data?.totalDepartments ?? tenantRes?.data?.data?.selectedCollegeDepartments ?? 0,
        totalSections: secRes?.data?.data?.totalElements ?? prev.totalSections,
        attendanceRate: departmentAdminRequest ? 0 : Number(dashRes?.data?.data?.attendanceRate ?? 0),
        collegeCode: tenantRes?.data?.data?.collegeCode || prev.collegeCode,
      }));
    } catch (error: any) {
      setStatsError(error?.response?.data?.message || error?.message || 'Could not load dashboard statistics.');
    }
  };

  useEffect(() => {
    setIsDepartmentAdmin(getActiveRole() === ROLE_DEPARTMENT_ADMIN);
    void fetchStats();
  }, []);

  useRealtimeRefresh('*', () => {
    void fetchStats();
  });

  return (
    <div className="erp-page space-y-6">
      {/* Header */}
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
        <div>
          <div className="flex items-center gap-2 text-xs font-semibold text-emerald-600 uppercase tracking-wider">
            <span>{isDepartmentAdmin ? 'Department Operations' : 'College Operations'}</span>
            <span>•</span>
            <span className="font-mono">{stats.collegeCode}</span>
          </div>
          <h1 className="text-2xl sm:text-[30px] font-bold text-slate-900 tracking-tight mt-0.5">
            {isDepartmentAdmin ? 'Department overview' : 'College operations'}
          </h1>
          <p className="text-xs sm:text-sm text-slate-500 mt-1">
            {isDepartmentAdmin
              ? 'Department-scoped faculty, students, courses, and academic activity.'
              : 'College-wide academic setup, faculty operations, and student services.'}
          </p>
        </div>

        <div className="flex items-center gap-2.5">
          <button
            onClick={fetchStats}
            className="p-2.5 rounded-xl border border-slate-200 bg-white hover:bg-slate-50 text-slate-600 text-xs font-semibold flex items-center gap-1.5 transition-colors"
          >
            <RefreshCw className="w-3.5 h-3.5" />
            <span>Refresh</span>
          </button>
          {!isDepartmentAdmin && <button
            onClick={() => router.push('/admin/department-admins')}
            className="px-4 py-2 bg-sky-600 hover:bg-sky-700 text-white rounded-xl text-xs font-bold shadow-sm shadow-sky-600/20 flex items-center gap-1.5 transition-all"
          >
            <Users className="w-4 h-4" />
            <span>Dept Admins</span>
          </button>}
          <button
            onClick={() => router.push('/admin/students')}
            className="px-4 py-2 bg-emerald-600 hover:bg-emerald-700 text-white rounded-xl text-xs font-bold shadow-sm shadow-emerald-600/20 flex items-center gap-1.5 transition-all"
          >
            <PlusCircle className="w-4 h-4" />
            <span>Admit Student</span>
          </button>
        </div>
      </div>

      {statsError && <div role="alert" className="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-800">{statsError}</div>}

      {/* KPI Stats */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <StatCard
          title="Faculty Members"
          value={stats.totalFaculty}
          subtitle="Faculty assigned to this scope"
          icon={Users}
          color="emerald"
          onClick={() => router.push('/admin/faculty')}
        />
        <StatCard
          title="Enrolled Students"
          value={stats.totalStudents}
          subtitle="Students assigned to this scope"
          icon={GraduationCap}
          color="sky"
          onClick={() => router.push('/admin/students')}
        />
        {!isDepartmentAdmin && <StatCard
          title="Classes & Sections"
          value={stats.totalSections}
          subtitle={isDepartmentAdmin ? 'Assigned department sections' : `Attendance rate: ${stats.attendanceRate.toFixed(1)}%`}
          icon={Layers}
          color="indigo"
          onClick={() => router.push('/admin/classes')}
        />}
        <StatCard
          title="Departments"
          value={stats.totalDepartments}
          subtitle="Active academic departments"
          icon={Building2}
          color="amber"
          onClick={() => router.push('/admin/departments')}
        />
      </div>

      <section className={`grid grid-cols-1 ${isDepartmentAdmin ? '' : 'xl:grid-cols-[1.15fr_1fr]'} gap-4`}>
        {!isDepartmentAdmin && <div className="bg-white rounded-[14px] border border-slate-200 p-5 sm:p-6">
          <div className="flex items-start justify-between gap-4">
            <div>
              <h2 className="text-base font-semibold text-slate-900">Attendance snapshot</h2>
              <p className="mt-1 text-sm text-slate-500">Current institution-wide attendance rate.</p>
            </div>
            <span className="text-2xl font-bold tracking-tight text-slate-900">{stats.attendanceRate.toFixed(1)}%</span>
          </div>
          <div className="mt-5 h-2.5 overflow-hidden rounded-full bg-slate-100" role="progressbar" aria-label="Attendance rate" aria-valuemin={0} aria-valuemax={100} aria-valuenow={Math.max(0, Math.min(100, stats.attendanceRate))}>
            <div className="h-full rounded-full bg-blue-700 transition-[width] duration-500" style={{ width: `${Math.max(0, Math.min(100, stats.attendanceRate))}%` }} />
          </div>
          <div className="mt-3 flex items-center justify-between text-xs text-slate-500">
            <span>Based on recorded attendance</span>
            <button type="button" onClick={() => router.push('/admin/classes')} className="font-semibold text-blue-700 hover:text-blue-900">Review classes</button>
          </div>
        </div>}
        <div className="bg-white rounded-[14px] border border-slate-200 p-5 sm:p-6">
          <h2 className="text-base font-semibold text-slate-900">Administration shortcuts</h2>
          <p className="mt-1 text-sm text-slate-500">Frequently used academic operations.</p>
          <div className="mt-4 flex flex-wrap gap-2">
            {(isDepartmentAdmin
              ? [
                  { label: 'Faculty directory', href: '/admin/faculty' },
                  { label: 'Student directory', href: '/admin/students' },
                  { label: 'Notices', href: '/notices' },
                ]
              : [
                  { label: 'Academic setup', href: '/admin/academics' },
                  { label: 'Course allocations', href: '/admin/allocations' },
                  { label: 'Exams and results', href: '/admin/exams' },
                  { label: 'Fees and billing', href: '/admin/fees' },
                  { label: 'Notices', href: '/notices' },
                ]).map((item) => (
              <button key={item.href} type="button" onClick={() => router.push(item.href)} className="rounded-lg border border-slate-200 px-3 py-2 text-xs font-semibold text-slate-700 hover:border-blue-300 hover:bg-blue-50/50 hover:text-blue-800 transition-colors">
                {item.label}
              </button>
            ))}
          </div>
        </div>
      </section>
    </div>
  );
}
