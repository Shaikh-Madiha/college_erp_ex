'use client';

import React, { useState, useEffect } from 'react';
import { useRouter } from 'next/navigation';
import {
  Building2,
  Users,
  GraduationCap,
  School,
  ShieldAlert,
  ArrowRight,
  PlusCircle,
  RefreshCw,
  BookOpen,
  CalendarCheck
} from 'lucide-react';
import apiClient from '@/lib/api';
import { useRealtimeRefresh } from '@/lib/realtime';
import StatCard from '@/components/shared/StatCard';
import { TenantAdminStats } from '@/lib/types';
import { getStoredUser } from '@/lib/auth';

export default function TenantAdminDashboard() {
  const router = useRouter();
  const [viewScope, setViewScope] = useState<'all' | 'selected'>('all');
  const [stats, setStats] = useState<TenantAdminStats>({
    collegeId: 0,
    collegeCode: 'INST',
    collegeName: 'Institution Overview',
    scopeLabel: 'Tenant-Wide',
    totalColleges: 0,
    selectedCollegeDepartments: 0,
    selectedCollegeCampuses: 0,
    selectedCollegeFaculty: 0,
    selectedCollegeStudents: 0,
    selectedCollegeAdmins: 0,
    totalAdmins: 0,
    totalDepartments: 0,
    totalCampuses: 0,
    totalFaculty: 0,
    totalStudents: 0,
  });
  const [loading, setLoading] = useState(true);

  const fetchStats = async () => {
    setLoading(true);
    try {
      const activeCollegeId = getStoredUser()?.collegeId;
      const res = await apiClient.get('/api/v1/tenant-admin/stats', {
        params: activeCollegeId ? { collegeId: activeCollegeId } : {},
      });
      if (res.data?.success && res.data?.data) {
        setStats(res.data.data);
      }
    } catch (err) {
      console.error('Failed to fetch tenant admin stats', err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void fetchStats();
  }, []);

  useRealtimeRefresh('*', () => {
    void fetchStats();
  });

  const showAll = viewScope === 'all' && stats.totalColleges > 1;
  const displayedDepartments = showAll ? stats.totalDepartments : stats.selectedCollegeDepartments;
  const displayedFaculty = showAll ? stats.totalFaculty : (stats.selectedCollegeFaculty ?? stats.totalFaculty);
  const displayedStudents = showAll ? stats.totalStudents : (stats.selectedCollegeStudents ?? stats.totalStudents);
  const displayedAdmins = showAll ? stats.totalAdmins : (stats.selectedCollegeAdmins ?? stats.totalAdmins);
  const scopeText = showAll
    ? `${stats.scopeLabel || 'Tenant-Wide'} (${stats.totalColleges} institute${stats.totalColleges === 1 ? '' : 's'})`
    : `${stats.collegeCode} only`;

  return (
    <div className="erp-page space-y-6">
      {/* College Scope Header */}
      <div className="bg-white rounded-[14px] p-6 sm:p-7 text-slate-900 border border-slate-200 shadow-[0_1px_2px_rgba(20,35,60,0.03)]">
        <div className="flex flex-col md:flex-row md:items-center justify-between gap-6">
          <div className="space-y-2">
            <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-blue-50 text-blue-800 text-xs font-semibold border border-blue-100">
              <span>Tenant Overview</span>
              <span>•</span>
              <span className="font-mono">{stats.collegeCode}</span>
            </div>
            <h1 className="text-2xl sm:text-[30px] font-bold tracking-tight text-slate-900">
              {stats.collegeName}
            </h1>
            <p className="text-sm text-slate-600 max-w-xl">
              Central institutional control center. Oversee departmental delegations, manage campus facilities, and track college-wide academic metrics.
            </p>
            <p className="text-xs text-slate-500 font-medium">
              Showing {scopeText}. {stats.totalColleges > 1 ? `Switch scope below to compare all ${stats.totalColleges} institutes against ${stats.collegeCode} (${stats.selectedCollegeDepartments} dept${stats.selectedCollegeDepartments === 1 ? '' : 's'}).` : ''}
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-2.5">
            {stats.totalColleges > 1 && (
              <div className="inline-flex rounded-lg bg-slate-100 p-1 border border-slate-200">
                <button
                  type="button"
                  onClick={() => setViewScope('all')}
                  className={`px-3 py-1.5 rounded-lg text-xs font-bold transition-colors ${
                    viewScope === 'all' ? 'bg-white text-slate-900 shadow-sm' : 'text-slate-600 hover:text-slate-900'
                  }`}
                >
                  All Institutes ({stats.totalColleges})
                </button>
                <button
                  type="button"
                  onClick={() => setViewScope('selected')}
                  className={`px-3 py-1.5 rounded-lg text-xs font-bold transition-colors ${
                    viewScope === 'selected' ? 'bg-white text-slate-900 shadow-sm' : 'text-slate-600 hover:text-slate-900'
                  }`}
                >
                  {stats.collegeCode} Only
                </button>
              </div>
            )}
            <button
              onClick={fetchStats}
              className="erp-button px-3 bg-white hover:bg-slate-50 text-slate-700 text-xs font-semibold flex items-center gap-1.5 transition-colors border border-slate-200"
            >
              <RefreshCw className={`w-4 h-4 ${loading ? 'animate-spin' : ''}`} />
              <span>Refresh</span>
            </button>
            <button
              onClick={() => router.push('/tenant-admin/admins')}
              className="erp-button px-3.5 bg-blue-700 hover:bg-blue-800 text-white text-xs font-semibold flex items-center gap-1.5 transition-all"
            >
              <PlusCircle className="w-4 h-4" />
              <span>Manage Admins</span>
            </button>
          </div>
        </div>
      </div>

      {/* KPI Metric Strip */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-4">
        <StatCard
          title="Institutes"
          value={stats.totalColleges}
          subtitle={stats.scopeLabel || 'Accessible institutes'}
          icon={School}
          color="purple"
          onClick={() => router.push('/tenant-admin/institutes')}
        />
        <StatCard
          title="Departments"
          value={displayedDepartments}
          subtitle={showAll ? `${stats.selectedCollegeDepartments} in ${stats.collegeCode} · ${stats.totalDepartments} total` : `In ${stats.collegeCode} (${stats.totalDepartments} total)`}
          icon={Building2}
          color="indigo"
          onClick={() => router.push('/admin/departments')}
        />
        <StatCard
          title="Teaching Faculty"
          value={displayedFaculty}
          subtitle={scopeText}
          icon={Users}
          color="emerald"
          onClick={() => router.push('/admin/faculty')}
        />
        <StatCard
          title="Enrolled Cohorts"
          value={displayedStudents}
          subtitle={scopeText}
          icon={GraduationCap}
          color="sky"
          onClick={() => router.push('/admin/students')}
        />
        <StatCard
          title="Delegated Admins"
          value={displayedAdmins}
          subtitle={scopeText}
          icon={ShieldAlert}
          color="amber"
          onClick={() => router.push('/tenant-admin/admins')}
        />
      </div>

      <section className="bg-white rounded-[14px] border border-slate-200 p-5 sm:p-6">
        <div className="mb-4">
          <h2 className="text-base font-semibold text-slate-900">Institution management</h2>
          <p className="mt-1 text-sm text-slate-500">Continue with the most common tenant administration tasks.</p>
        </div>
        <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-4 gap-3">
          {[
            { label: 'Manage institutes', detail: 'Institution profiles and status', href: '/tenant-admin/institutes', icon: School },
            { label: 'Admin accounts', detail: 'Manage delegated administrators', href: '/tenant-admin/admins', icon: Users },
            { label: 'Campus facilities', detail: 'Review campuses and locations', href: '/tenant-admin/campuses', icon: Building2 },
            { label: 'Academic settings', detail: 'Institution-wide preferences', href: '/tenant-admin/settings', icon: BookOpen },
          ].map((item) => {
            const Icon = item.icon;
            return (
              <button key={item.href} type="button" onClick={() => router.push(item.href)} className="group rounded-xl border border-slate-200 p-4 text-left hover:border-blue-300 hover:bg-blue-50/40 transition-colors">
                <span className="flex h-9 w-9 items-center justify-center rounded-lg bg-slate-100 text-slate-700 group-hover:bg-blue-100 group-hover:text-blue-800"><Icon className="h-4 w-4" /></span>
                <span className="mt-3 block text-sm font-semibold text-slate-900">{item.label}</span>
                <span className="mt-1 block text-xs text-slate-500">{item.detail}</span>
              </button>
            );
          })}
        </div>
      </section>
    </div>
  );
}
