'use client';

import React, { useState, useEffect } from 'react';
import { useRouter } from 'next/navigation';
import {
  BookOpen,
  Users,
  FileCheck2,
  Timer,
  CalendarCheck,
  ArrowRight,
  RefreshCw,
} from 'lucide-react';
import apiClient from '@/lib/api';
import { useRealtimeRefresh } from '@/lib/realtime';
import StatCard from '@/components/shared/StatCard';
import { Assignment, OnlineExam, AuthUser } from '@/lib/types';
import { getStoredUser, setStoredUser } from '@/lib/auth';

export default function FacultyDashboard() {
  const router = useRouter();
  const [user, setUser] = useState<AuthUser | null>(null);
  const [assignments, setAssignments] = useState<Assignment[]>([]);
  const [exams, setExams] = useState<OnlineExam[]>([]);
  const [allocatedCoursesCount, setAllocatedCoursesCount] = useState<number>(0);
  const [studentCount, setStudentCount] = useState<number>(0);
  const [loading, setLoading] = useState(true);

  const fetchFacultyData = async () => {
    setLoading(true);
    try {
      let currentUser = getStoredUser();
      try {
        const meRes = await apiClient.get('/api/v1/auth/me');
        if (meRes.data?.success && meRes.data?.data) {
          currentUser = { ...currentUser, ...meRes.data.data };
          if (currentUser) setStoredUser(currentUser);
        }
      } catch {
        // use stored user if /me fails
      }
      setUser(currentUser);

      const facultyId = currentUser?.facultyId;
      const collegeId = currentUser?.collegeId;

      const [asgnRes, examRes, stuRes, allocRes] = await Promise.all([
        facultyId ? apiClient.get(`/api/v1/assignments/faculty/${facultyId}`).catch(() => null) : Promise.resolve(null),
        facultyId ? apiClient.get(`/api/v1/online-exams/faculty/${facultyId}`).catch(() => null) : Promise.resolve(null),
        apiClient.get('/api/v1/students', { params: collegeId ? { collegeId } : {} }).catch(() => null),
        facultyId ? apiClient.get(`/api/v1/academic/subjects/allocations/faculty/${facultyId}`).catch(() => null) : Promise.resolve(null),
      ]);

      if (Array.isArray(asgnRes?.data?.data)) {
        setAssignments(asgnRes.data.data);
      }
      if (Array.isArray(examRes?.data?.data)) {
        setExams(examRes.data.data);
      }
      if (stuRes?.data?.data?.totalElements != null) {
        setStudentCount(stuRes.data.data.totalElements);
      }
      if (Array.isArray(allocRes?.data?.data)) {
        setAllocatedCoursesCount(allocRes.data.data.length);
      }
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchFacultyData();
  }, []);

  useRealtimeRefresh(['ALLOCATION', 'STUDENT', 'ATTENDANCE', 'EXAM', 'MARKS', 'NOTICE', 'FACULTY'], () => {
    void fetchFacultyData();
  });

  const fullName = user?.firstName
    ? `${user.firstName} ${user.lastName || ''}`.trim()
    : user?.username || 'Faculty Member';

  return (
    <div className="erp-page space-y-6">
      {/* Faculty Hero Banner */}
      <div className="bg-white rounded-[14px] p-6 sm:p-7 text-slate-900 border border-slate-200 shadow-[0_1px_2px_rgba(20,35,60,0.03)]">
        <div className="flex flex-col md:flex-row md:items-center justify-between gap-6">
          <div className="space-y-2">
            <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-blue-50 text-blue-800 text-xs font-semibold border border-blue-100">
              <span>Teaching Workspace</span>
              {user?.employeeId && (
                <>
                  <span>•</span>
                  <span className="font-mono">{user.employeeId}</span>
                </>
              )}
            </div>
            <h1 className="text-2xl sm:text-[30px] font-bold tracking-tight text-slate-900">
              {fullName}&apos;s Academic Studio
            </h1>
            <p className="text-sm text-slate-600 max-w-xl">
              {user?.designation || 'Teaching Staff'}
              {user?.collegeName ? ` · ${user.collegeName}` : ''}
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-2.5">
            <button
              onClick={fetchFacultyData}
              className="erp-button px-3 bg-white hover:bg-slate-50 text-slate-700 text-xs font-semibold flex items-center gap-1.5 transition-colors border border-slate-200"
            >
              <RefreshCw className="w-4 h-4" />
              <span>Refresh</span>
            </button>
            <button
              onClick={() => router.push('/faculty/attendance')}
              className="erp-button px-3.5 bg-blue-700 hover:bg-blue-800 text-white text-xs font-semibold flex items-center gap-1.5 transition-all"
            >
              <CalendarCheck className="w-4 h-4" />
              <span>Take Attendance</span>
            </button>
          </div>
        </div>
      </div>

      {/* KPI Stats */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <StatCard
          title="Assignments"
          value={loading ? '...' : assignments.length}
          subtitle={assignments.length > 0 ? `${assignments.length} authored assignment(s)` : 'No assignments created yet'}
          icon={FileCheck2}
          color="amber"
          onClick={() => router.push('/faculty/assignments')}
        />
        <StatCard
          title="Online Exams"
          value={loading ? '...' : exams.length}
          subtitle={exams.length > 0 ? `${exams.length} authored exam(s)` : 'No online exams created yet'}
          icon={Timer}
          color="purple"
          onClick={() => router.push('/faculty/online-exams')}
        />
        <StatCard
          title="Students in Institution"
          value={loading ? '...' : studentCount}
          subtitle="Live student roster count"
          icon={Users}
          color="sky"
          onClick={() => router.push('/faculty/classes')}
        />
        <StatCard
          title="Allocated Courses"
          value={loading ? '...' : allocatedCoursesCount}
          subtitle={allocatedCoursesCount > 0 ? 'Syllabus units & study materials' : 'Open syllabus studio'}
          icon={BookOpen}
          color="emerald"
          onClick={() => router.push('/faculty/syllabus')}
        />
      </div>

      <section className="bg-white rounded-[14px] border border-slate-200 p-5 sm:p-6">
        <div className="mb-4">
          <h2 className="text-base font-semibold text-slate-900">Teaching workspace</h2>
          <p className="mt-1 text-sm text-slate-500">Open a teaching tool to continue your day.</p>
        </div>
        <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-4 gap-3">
          {[
            { label: 'Record attendance', detail: 'Mark a class session', href: '/faculty/attendance', icon: CalendarCheck },
            { label: 'Manage assignments', detail: 'Publish work and review submissions', href: '/faculty/assignments', icon: FileCheck2 },
            { label: 'Online exams', detail: 'Manage assessments and attempts', href: '/faculty/online-exams', icon: Timer },
            { label: 'Syllabus and materials', detail: 'Update course learning resources', href: '/faculty/syllabus', icon: BookOpen },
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
