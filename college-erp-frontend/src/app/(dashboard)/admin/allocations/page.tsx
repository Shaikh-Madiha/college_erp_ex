'use client';

import React, { useState, useEffect, useCallback } from 'react';
import { BookOpen, Users, PlusCircle, Trash2, CheckCircle2, AlertCircle } from 'lucide-react';
import apiClient from '@/lib/api';
import { getActiveRole, getStoredUser, ROLE_DEPARTMENT_ADMIN } from '@/lib/auth';

export default function AdminAllocationsPage() {
  const [tab, setTab] = useState<'allocations' | 'enrollments'>('allocations');
  const [allocations, setAllocations] = useState<any[]>([]);
  const [enrollments, setEnrollments] = useState<any[]>([]);
  const [facultyList, setFacultyList] = useState<any[]>([]);
  const [courses, setCourses] = useState<any[]>([]);
  const [sections, setSections] = useState<any[]>([]);
  const [academicYears, setAcademicYears] = useState<any[]>([]);
  const [students, setStudents] = useState<any[]>([]);
  const [loading, setLoading] = useState(true);
  const [msg, setMsg] = useState<{ type: 'success' | 'error'; text: string } | null>(null);
  const [departmentAdmin, setDepartmentAdmin] = useState(false);

  useEffect(() => { setDepartmentAdmin(getActiveRole() === ROLE_DEPARTMENT_ADMIN); }, []);

  const [allocForm, setAllocForm] = useState({
    facultyId: '',
    courseId: '',
    sectionId: '',
    academicYearId: '',
  });

  const [enrollForm, setEnrollForm] = useState({
    mode: 'SINGLE' as 'SINGLE' | 'COHORT',
    studentId: '',
    courseId: '',
    sectionId: '',
    academicYearId: '',
    semesterNumber: 1,
  });

  const loadAll = useCallback(async () => {
    if (getActiveRole() === ROLE_DEPARTMENT_ADMIN) {
      setLoading(false);
      return;
    }
    const user = getStoredUser();
    setLoading(true);
    try {
      const collegeParams = user?.collegeId ? { collegeId: user.collegeId } : {};
      const [allocRes, enrollRes, facRes, courseRes, secRes, ayRes, stuRes] = await Promise.all([
        apiClient.get('/api/v1/academic/subjects/allocations', { params: collegeParams }).catch(() => null),
        apiClient.get('/api/v1/enrollments', { params: collegeParams }).catch(() => null),
        apiClient.get('/api/v1/faculty', { params: { size: 100, ...collegeParams } }).catch(() => null),
        apiClient.get('/api/v1/academic/subjects', { params: { size: 100, ...collegeParams } }).catch(() => null),
        apiClient.get('/api/v1/sections', { params: { size: 100, ...collegeParams } }).catch(() => null),
        apiClient.get('/api/v1/academic-years', { params: collegeParams }).catch(() => null),
        apiClient.get('/api/v1/students', { params: { size: 100, ...collegeParams } }).catch(() => null),
      ]);

      setAllocations(Array.isArray(allocRes?.data?.data) ? allocRes.data.data : []);
      setEnrollments(Array.isArray(enrollRes?.data?.data) ? enrollRes.data.data : []);
      setFacultyList(facRes?.data?.data?.content || facRes?.data?.data || []);
      setCourses(courseRes?.data?.data?.content || courseRes?.data?.data || []);
      setSections(secRes?.data?.data?.content || secRes?.data?.data || []);
      setAcademicYears(Array.isArray(ayRes?.data?.data) ? ayRes.data.data : ayRes?.data?.data?.content || []);
      setStudents(stuRes?.data?.data?.content || stuRes?.data?.data || []);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadAll();
  }, [loadAll]);

  const handleAllocateFaculty = async (e: React.FormEvent) => {
    e.preventDefault();
    setMsg(null);
    try {
      await apiClient.post('/api/v1/academic/subjects/allocations', {
        facultyId: Number(allocForm.facultyId),
        courseId: Number(allocForm.courseId),
        sectionId: allocForm.sectionId ? Number(allocForm.sectionId) : null,
        academicYearId: allocForm.academicYearId ? Number(allocForm.academicYearId) : null,
      });
      setMsg({ type: 'success', text: 'Faculty allocated to course successfully!' });
      await loadAll();
    } catch (err: any) {
      setMsg({ type: 'error', text: err.response?.data?.message || 'Failed to allocate faculty' });
    }
  };

  const handleEnroll = async (e: React.FormEvent) => {
    e.preventDefault();
    setMsg(null);
    try {
      if (enrollForm.mode === 'SINGLE') {
        await apiClient.post('/api/v1/enrollments', {
          studentId: Number(enrollForm.studentId),
          courseId: Number(enrollForm.courseId),
          academicYearId: enrollForm.academicYearId ? Number(enrollForm.academicYearId) : null,
          semesterNumber: Number(enrollForm.semesterNumber),
        });
        setMsg({ type: 'success', text: 'Student enrolled in course successfully!' });
      } else {
        const res = await apiClient.post('/api/v1/enrollments/bulk-cohort', {
          courseId: Number(enrollForm.courseId),
          sectionId: enrollForm.sectionId ? Number(enrollForm.sectionId) : null,
          academicYearId: enrollForm.academicYearId ? Number(enrollForm.academicYearId) : null,
          semesterNumber: Number(enrollForm.semesterNumber),
        });
        setMsg({
          type: 'success',
          text: `Bulk cohort enrollment completed (${res.data?.data?.enrolledCount ?? 0} students enrolled)!`,
        });
      }
      await loadAll();
    } catch (err: any) {
      setMsg({ type: 'error', text: err.response?.data?.message || 'Failed to process course enrollment' });
    }
  };

  const handleRemoveAllocation = async (publicId: string) => {
    try {
      await apiClient.delete(`/api/v1/academic/subjects/allocations/${publicId}`);
      await loadAll();
    } catch {
      // ignore
    }
  };

  const handleDropEnrollment = async (publicId: string) => {
    try {
      await apiClient.delete(`/api/v1/enrollments/${publicId}`);
      await loadAll();
    } catch {
      // ignore
    }
  };

  if (departmentAdmin) {
    return <div role="alert" className="rounded-2xl border border-amber-200 bg-amber-50 p-5 text-sm text-amber-950"><h1 className="font-semibold">Course allocations are unavailable</h1><p className="mt-1 text-amber-900">The current allocations API lists data by college and does not apply department scope. This page is hidden until the API enforces the assigned department.</p></div>;
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <div className="text-xs font-semibold text-indigo-600 uppercase tracking-wider">
            Academic Operations
          </div>
          <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight mt-0.5">
            Faculty Course Allocations &amp; Student Enrollments
          </h1>
          <p className="text-xs text-slate-500 mt-1">
            Assign faculty teaching loads and manage individual or cohort-wide student course enrollments.
          </p>
        </div>

        <div className="flex bg-slate-100 p-1 rounded-xl">
          <button
            onClick={() => setTab('allocations')}
            className={`px-3.5 py-1.5 rounded-lg text-xs font-bold transition-colors ${
              tab === 'allocations' ? 'bg-white text-indigo-700 shadow-xs' : 'text-slate-600'
            }`}
          >
            Faculty Allocations ({allocations.length})
          </button>
          <button
            onClick={() => setTab('enrollments')}
            className={`px-3.5 py-1.5 rounded-lg text-xs font-bold transition-colors ${
              tab === 'enrollments' ? 'bg-white text-indigo-700 shadow-xs' : 'text-slate-600'
            }`}
          >
            Student Enrollments ({enrollments.length})
          </button>
        </div>
      </div>

      {msg && (
        <div
          className={`p-3 rounded-xl text-xs flex items-center gap-2 border ${
            msg.type === 'success'
              ? 'bg-emerald-50 text-emerald-800 border-emerald-200'
              : 'bg-rose-50 text-rose-800 border-rose-200'
          }`}
        >
          {msg.type === 'success' ? <CheckCircle2 className="w-4 h-4" /> : <AlertCircle className="w-4 h-4" />}
          <span>{msg.text}</span>
        </div>
      )}

      {tab === 'allocations' ? (
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          <form
            onSubmit={handleAllocateFaculty}
            className="bg-white rounded-2xl border border-slate-200/80 shadow-xs p-5 space-y-3.5 h-fit"
          >
            <h2 className="text-sm font-bold text-slate-900 flex items-center gap-2">
              <Users className="w-4 h-4 text-indigo-600" />
              <span>Assign Faculty to Course</span>
            </h2>

            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Faculty Member</label>
              <select
                required
                value={allocForm.facultyId}
                onChange={(e) => setAllocForm({ ...allocForm, facultyId: e.target.value })}
                className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs text-slate-800"
              >
                <option value="">Select faculty...</option>
                {facultyList.map((f: any) => (
                  <option key={f.id} value={f.id}>
                    {f.fullName || `${f.firstName} ${f.lastName || ''}`} ({f.employeeId})
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Course / Subject</label>
              <select
                required
                value={allocForm.courseId}
                onChange={(e) => setAllocForm({ ...allocForm, courseId: e.target.value })}
                className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs text-slate-800"
              >
                <option value="">Select course...</option>
                {courses.map((c: any) => (
                  <option key={c.id} value={c.id}>
                    {c.code} — {c.name}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Section (Optional)</label>
              <select
                value={allocForm.sectionId}
                onChange={(e) => setAllocForm({ ...allocForm, sectionId: e.target.value })}
                className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs text-slate-800"
              >
                <option value="">All sections</option>
                {sections.map((s: any) => (
                  <option key={s.id} value={s.id}>
                    {s.name}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Academic Year</label>
              <select
                value={allocForm.academicYearId}
                onChange={(e) => setAllocForm({ ...allocForm, academicYearId: e.target.value })}
                className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs text-slate-800"
              >
                <option value="">Current / Default</option>
                {academicYears.map((ay: any) => (
                  <option key={ay.id} value={ay.id}>
                    {ay.yearName}
                  </option>
                ))}
              </select>
            </div>

            <button
              type="submit"
              className="w-full py-2.5 bg-indigo-600 hover:bg-indigo-700 text-white rounded-xl text-xs font-bold flex items-center justify-center gap-1.5"
            >
              <PlusCircle className="w-4 h-4" />
              <span>Allocate Faculty</span>
            </button>
          </form>

          <div className="lg:col-span-2 bg-white rounded-2xl border border-slate-200/80 shadow-xs overflow-hidden">
            <div className="p-4 border-b border-slate-100 bg-slate-50/50 text-xs font-bold text-slate-800 uppercase tracking-wider">
              Active Faculty Allocations
            </div>
            {loading ? (
              <div className="p-8 text-center text-xs text-slate-400">Loading allocations...</div>
            ) : allocations.length === 0 ? (
              <div className="p-8 text-center text-xs text-slate-400">No faculty allocations configured yet.</div>
            ) : (
              <div className="divide-y divide-slate-100">
                {allocations.map((a: any) => (
                  <div key={a.publicId || a.id} className="p-4 flex items-center justify-between gap-3 text-xs">
                    <div>
                      <div className="font-bold text-slate-900">
                        {a.courseCode} — {a.courseName}
                      </div>
                      <div className="text-slate-500 mt-0.5">
                        Faculty: <strong className="text-slate-700">{a.facultyName}</strong>
                        {a.sectionName ? ` · ${a.sectionName}` : ''}
                      </div>
                    </div>
                    <button
                      onClick={() => void handleRemoveAllocation(a.publicId)}
                      className="p-2 rounded-lg text-slate-400 hover:text-rose-600 hover:bg-rose-50"
                      title="Remove allocation"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          <form
            onSubmit={handleEnroll}
            className="bg-white rounded-2xl border border-slate-200/80 shadow-xs p-5 space-y-3.5 h-fit"
          >
            <h2 className="text-sm font-bold text-slate-900 flex items-center gap-2">
              <BookOpen className="w-4 h-4 text-sky-600" />
              <span>Enroll Student / Cohort</span>
            </h2>

            <div className="flex gap-2">
              <button
                type="button"
                onClick={() => setEnrollForm({ ...enrollForm, mode: 'SINGLE' })}
                className={`flex-1 py-1.5 rounded-lg text-xs font-bold border ${
                  enrollForm.mode === 'SINGLE'
                    ? 'bg-sky-50 text-sky-700 border-sky-200'
                    : 'bg-slate-50 text-slate-600 border-slate-200'
                }`}
              >
                Single Student
              </button>
              <button
                type="button"
                onClick={() => setEnrollForm({ ...enrollForm, mode: 'COHORT' })}
                className={`flex-1 py-1.5 rounded-lg text-xs font-bold border ${
                  enrollForm.mode === 'COHORT'
                    ? 'bg-sky-50 text-sky-700 border-sky-200'
                    : 'bg-slate-50 text-slate-600 border-slate-200'
                }`}
              >
                Bulk Section
              </button>
            </div>

            {enrollForm.mode === 'SINGLE' ? (
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Student</label>
                <select
                  required
                  value={enrollForm.studentId}
                  onChange={(e) => setEnrollForm({ ...enrollForm, studentId: e.target.value })}
                  className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs text-slate-800"
                >
                  <option value="">Select student...</option>
                  {students.map((s: any) => (
                    <option key={s.id} value={s.id}>
                      {s.fullName || `${s.firstName} ${s.lastName || ''}`} ({s.enrolmentNo})
                    </option>
                  ))}
                </select>
              </div>
            ) : (
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Section</label>
                <select
                  value={enrollForm.sectionId}
                  onChange={(e) => setEnrollForm({ ...enrollForm, sectionId: e.target.value })}
                  className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs text-slate-800"
                >
                  <option value="">All college students</option>
                  {sections.map((s: any) => (
                    <option key={s.id} value={s.id}>
                      {s.name}
                    </option>
                  ))}
                </select>
              </div>
            )}

            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Course</label>
              <select
                required
                value={enrollForm.courseId}
                onChange={(e) => setEnrollForm({ ...enrollForm, courseId: e.target.value })}
                className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs text-slate-800"
              >
                <option value="">Select course...</option>
                {courses.map((c: any) => (
                  <option key={c.id} value={c.id}>
                    {c.code} — {c.name}
                  </option>
                ))}
              </select>
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Academic Year</label>
                <select
                  value={enrollForm.academicYearId}
                  onChange={(e) => setEnrollForm({ ...enrollForm, academicYearId: e.target.value })}
                  className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs text-slate-800"
                >
                  <option value="">Current</option>
                  {academicYears.map((ay: any) => (
                    <option key={ay.id} value={ay.id}>
                      {ay.yearName}
                    </option>
                  ))}
                </select>
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Semester</label>
                <input
                  type="number"
                  min={1}
                  max={12}
                  value={enrollForm.semesterNumber}
                  onChange={(e) => setEnrollForm({ ...enrollForm, semesterNumber: Number(e.target.value) })}
                  className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs text-slate-800"
                />
              </div>
            </div>

            <button
              type="submit"
              className="w-full py-2.5 bg-sky-600 hover:bg-sky-700 text-white rounded-xl text-xs font-bold flex items-center justify-center gap-1.5"
            >
              <PlusCircle className="w-4 h-4" />
              <span>{enrollForm.mode === 'SINGLE' ? 'Enroll Student' : 'Bulk Enroll Cohort'}</span>
            </button>
          </form>

          <div className="lg:col-span-2 bg-white rounded-2xl border border-slate-200/80 shadow-xs overflow-hidden">
            <div className="p-4 border-b border-slate-100 bg-slate-50/50 text-xs font-bold text-slate-800 uppercase tracking-wider">
              Active Student Enrollments
            </div>
            {loading ? (
              <div className="p-8 text-center text-xs text-slate-400">Loading enrollments...</div>
            ) : enrollments.length === 0 ? (
              <div className="p-8 text-center text-xs text-slate-400">No course enrollments recorded yet.</div>
            ) : (
              <div className="divide-y divide-slate-100">
                {enrollments.map((en: any) => (
                  <div key={en.publicId} className="p-4 flex items-center justify-between gap-3 text-xs">
                    <div>
                      <div className="font-bold text-slate-900">
                        {en.studentName} <span className="font-mono text-slate-500">({en.enrolmentNo})</span>
                      </div>
                      <div className="text-slate-500 mt-0.5">
                        {en.courseCode} — {en.courseName} · Sem {en.semesterNumber} ({en.academicYearName})
                      </div>
                    </div>
                    <button
                      onClick={() => void handleDropEnrollment(en.publicId)}
                      className="p-2 rounded-lg text-slate-400 hover:text-rose-600 hover:bg-rose-50"
                      title="Drop enrollment"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
