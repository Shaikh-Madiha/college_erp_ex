'use client';

import React, { FormEvent, useCallback, useEffect, useMemo, useState } from 'react';
import { AlertCircle, BookOpen, CheckCircle2, RefreshCw } from 'lucide-react';
import apiClient from '@/lib/api';
import { getStoredUser } from '@/lib/auth';
import { AcademicYear, Course, Department, Program } from '@/lib/types';

type SemesterOption = { id: number; programId: number; semesterNumber: number; academicYearId?: number };
type Feedback = { type: 'success' | 'error'; text: string } | null;

function rows<T>(response: any): T[] {
  const data = response?.data?.data;
  if (Array.isArray(data)) return data;
  if (Array.isArray(data?.content)) return data.content;
  return [];
}

function message(error: any, fallback: string) {
  return error?.response?.data?.message || error?.message || fallback;
}

export default function AcademicSetupPage() {
  const [departments, setDepartments] = useState<Department[]>([]);
  const [programs, setPrograms] = useState<Program[]>([]);
  const [courses, setCourses] = useState<Course[]>([]);
  const [years, setYears] = useState<AcademicYear[]>([]);
  const [semesters, setSemesters] = useState<SemesterOption[]>([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState('');
  const [feedback, setFeedback] = useState<Feedback>(null);

  const [programForm, setProgramForm] = useState({ departmentId: '', code: '', name: '', degreeType: 'BACHELOR', durationYears: '4', totalSemesters: '8' });
  const [courseForm, setCourseForm] = useState({ departmentId: '', programId: '', code: '', name: '', credits: '3', courseType: 'THEORY', semesterNumber: '1' });
  const [yearForm, setYearForm] = useState({ yearName: '', startDate: '', endDate: '' });
  const [semesterForm, setSemesterForm] = useState({ programId: '', academicYearId: '', semesterNumber: '1', termType: 'ODD', startDate: '', endDate: '' });

  const loadData = useCallback(async () => {
    setLoading(true);
    const collegeId = getStoredUser()?.collegeId;
    const params = collegeId ? { collegeId, page: 0, size: 100 } : { page: 0, size: 100 };
    try {
      const [deptRes, programRes, courseRes, yearRes, semesterRes] = await Promise.all([
        apiClient.get('/api/v1/departments', { params }),
        apiClient.get('/api/v1/programs', { params }),
        apiClient.get('/api/v1/academic/subjects', { params: { ...params, sortBy: 'name' } }),
        apiClient.get('/api/v1/academic-years', { params: collegeId ? { collegeId } : {} }),
        apiClient.get('/api/v1/semesters', { params }),
      ]);
      const deptRows = rows<Department>(deptRes);
      const programRows = rows<Program>(programRes);
      setDepartments(deptRows);
      setPrograms(programRows);
      setCourses(rows<Course>(courseRes));
      setYears(rows<AcademicYear>(yearRes));
      setSemesters(rows<SemesterOption>(semesterRes));
      setProgramForm((current) => ({ ...current, departmentId: current.departmentId || String(deptRows[0]?.id || '') }));
      setCourseForm((current) => ({ ...current, departmentId: current.departmentId || String(deptRows[0]?.id || '') }));
      setSemesterForm((current) => ({
        ...current,
        programId: current.programId || String(programRows[0]?.id || ''),
        academicYearId: current.academicYearId || String(rows<AcademicYear>(yearRes)[0]?.id || ''),
      }));
    } catch (error) {
      setFeedback({ type: 'error', text: message(error, 'Academic records could not be loaded.') });
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { void loadData(); }, [loadData]);

  const coursePrograms = useMemo(
    () => programs.filter((program) => String(program.departmentId) === courseForm.departmentId),
    [programs, courseForm.departmentId]
  );

  const save = async (key: string, event: FormEvent, action: () => Promise<void>, success: string) => {
    event.preventDefault();
    setSaving(key);
    setFeedback(null);
    try {
      await action();
      setFeedback({ type: 'success', text: success });
      await loadData();
    } catch (error) {
      setFeedback({ type: 'error', text: message(error, 'Could not save this academic record.') });
    } finally {
      setSaving('');
    }
  };

  const fieldClass = 'mt-1 w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm text-slate-800';
  const labelClass = 'block text-xs font-semibold text-slate-700';

  return (
    <main className="max-w-6xl space-y-6">
      <header className="flex flex-col justify-between gap-3 sm:flex-row sm:items-center">
        <div><div className="text-xs font-semibold uppercase tracking-wider text-indigo-600">Academic Master Data</div><h1 className="mt-1 text-2xl font-extrabold text-slate-900">Academic Setup</h1><p className="mt-1 text-sm text-slate-500">Create the related records used by course, faculty, student, section, and exam selectors.</p></div>
        <button type="button" onClick={() => void loadData()} disabled={loading} className="inline-flex items-center gap-2 self-start rounded-xl border border-slate-200 bg-white px-3 py-2 text-xs font-semibold text-slate-700 disabled:opacity-50"><RefreshCw className={`h-4 w-4 ${loading ? 'animate-spin' : ''}`} /> Reload options</button>
      </header>

      {feedback && <div className={`flex items-center gap-2 rounded-xl border p-3 text-sm ${feedback.type === 'success' ? 'border-emerald-200 bg-emerald-50 text-emerald-800' : 'border-rose-200 bg-rose-50 text-rose-800'}`}>{feedback.type === 'success' ? <CheckCircle2 className="h-4 w-4" /> : <AlertCircle className="h-4 w-4" />}{feedback.text}</div>}
      {!loading && <div className="rounded-xl border border-sky-200 bg-sky-50 p-3 text-xs text-sky-900">Loaded {departments.length} departments, {programs.length} programs, {courses.length} courses, {years.length} academic years, and {semesters.length} semesters for the current scope. A selector stays empty when its parent record has not been created yet.</div>}
      {!loading && departments.length === 0 && <div className="rounded-xl border border-amber-200 bg-amber-50 p-3 text-sm text-amber-900">This institute has no departments yet. <a className="font-bold underline" href="/admin/departments">Add a department first</a>, then return here to create programs and courses.</div>}
      {!loading && programs.length > 0 && years.length === 0 && <div className="rounded-xl border border-amber-200 bg-amber-50 p-3 text-sm text-amber-900">Add an academic year below to enable semester and exam term selectors.</div>}

      <div className="grid gap-5 lg:grid-cols-2">
        <section className="rounded-2xl border border-slate-200 bg-white p-5">
          <h2 className="flex items-center gap-2 font-bold text-slate-900"><BookOpen className="h-4 w-4 text-indigo-600" /> Add program</h2>
          <p className="mb-4 mt-1 text-xs text-slate-500">Programs are linked to a department and feed student and semester selectors.</p>
          <form className="space-y-3" onSubmit={(event) => void save('program', event, async () => { await apiClient.post('/api/v1/programs', { departmentId: Number(programForm.departmentId), code: programForm.code.trim().toUpperCase(), name: programForm.name.trim(), degreeType: programForm.degreeType, durationYears: Number(programForm.durationYears), totalSemesters: Number(programForm.totalSemesters) }); setProgramForm((current) => ({ ...current, code: '', name: '' })); }, 'Program added.') }>
            <label className={labelClass}>Department<select required className={fieldClass} value={programForm.departmentId} onChange={(e) => setProgramForm({ ...programForm, departmentId: e.target.value })}><option value="">Select department</option>{departments.map((d) => <option key={d.id} value={d.id}>{d.code} · {d.name}</option>)}</select></label>
            <div className="grid gap-3 sm:grid-cols-2"><label className={labelClass}>Program code<input required maxLength={50} className={fieldClass} value={programForm.code} onChange={(e) => setProgramForm({ ...programForm, code: e.target.value })} /></label><label className={labelClass}>Program name<input required maxLength={255} className={fieldClass} value={programForm.name} onChange={(e) => setProgramForm({ ...programForm, name: e.target.value })} /></label></div>
            <div className="grid gap-3 sm:grid-cols-3"><label className={labelClass}>Degree type<select className={fieldClass} value={programForm.degreeType} onChange={(e) => setProgramForm({ ...programForm, degreeType: e.target.value })}><option value="BACHELOR">Bachelor</option><option value="MASTER">Master</option><option value="DIPLOMA">Diploma</option><option value="DOCTORATE">Doctorate</option><option value="CERTIFICATE">Certificate</option></select></label><label className={labelClass}>Years<input type="number" min="1" max="10" required className={fieldClass} value={programForm.durationYears} onChange={(e) => setProgramForm({ ...programForm, durationYears: e.target.value })} /></label><label className={labelClass}>Semesters<input type="number" min="1" max="20" required className={fieldClass} value={programForm.totalSemesters} onChange={(e) => setProgramForm({ ...programForm, totalSemesters: e.target.value })} /></label></div>
            <button disabled={saving === 'program' || !departments.length} className="rounded-lg bg-indigo-600 px-4 py-2 text-sm font-bold text-white disabled:opacity-50">{saving === 'program' ? 'Saving…' : 'Add program'}</button>
          </form>
        </section>

        <section className="rounded-2xl border border-slate-200 bg-white p-5">
          <h2 className="flex items-center gap-2 font-bold text-slate-900"><BookOpen className="h-4 w-4 text-indigo-600" /> Add course / subject</h2>
          <p className="mb-4 mt-1 text-xs text-slate-500">Courses are linked to a department and program, then appear in allocation and exam selectors.</p>
          <form className="space-y-3" onSubmit={(event) => void save('course', event, async () => { await apiClient.post('/api/v1/academic/subjects', { departmentId: Number(courseForm.departmentId), programId: courseForm.programId ? Number(courseForm.programId) : null, code: courseForm.code.trim().toUpperCase(), name: courseForm.name.trim(), credits: Number(courseForm.credits), courseType: courseForm.courseType, semesterNumber: Number(courseForm.semesterNumber) }); setCourseForm((current) => ({ ...current, code: '', name: '' })); }, 'Course added.') }>
            <label className={labelClass}>Department<select required className={fieldClass} value={courseForm.departmentId} onChange={(e) => setCourseForm({ ...courseForm, departmentId: e.target.value, programId: '' })}><option value="">Select department</option>{departments.map((d) => <option key={d.id} value={d.id}>{d.code} · {d.name}</option>)}</select></label>
            <label className={labelClass}>Program<select className={fieldClass} value={courseForm.programId} onChange={(e) => setCourseForm({ ...courseForm, programId: e.target.value })}><option value="">Department-wide course</option>{coursePrograms.map((p) => <option key={p.id} value={p.id}>{p.code} · {p.name}</option>)}</select></label>
            <div className="grid gap-3 sm:grid-cols-2"><label className={labelClass}>Course code<input required maxLength={50} className={fieldClass} value={courseForm.code} onChange={(e) => setCourseForm({ ...courseForm, code: e.target.value })} /></label><label className={labelClass}>Course name<input required maxLength={255} className={fieldClass} value={courseForm.name} onChange={(e) => setCourseForm({ ...courseForm, name: e.target.value })} /></label></div>
            <div className="grid gap-3 sm:grid-cols-3"><label className={labelClass}>Credits<input type="number" min="1" required className={fieldClass} value={courseForm.credits} onChange={(e) => setCourseForm({ ...courseForm, credits: e.target.value })} /></label><label className={labelClass}>Type<select className={fieldClass} value={courseForm.courseType} onChange={(e) => setCourseForm({ ...courseForm, courseType: e.target.value })}><option value="THEORY">Theory</option><option value="PRACTICAL">Practical</option><option value="PROJECT">Project</option><option value="ELECTIVE">Elective</option></select></label><label className={labelClass}>Semester<input type="number" min="1" required className={fieldClass} value={courseForm.semesterNumber} onChange={(e) => setCourseForm({ ...courseForm, semesterNumber: e.target.value })} /></label></div>
            <button disabled={saving === 'course' || !departments.length} className="rounded-lg bg-indigo-600 px-4 py-2 text-sm font-bold text-white disabled:opacity-50">{saving === 'course' ? 'Saving…' : 'Add course'}</button>
          </form>
        </section>

        <section className="rounded-2xl border border-slate-200 bg-white p-5">
          <h2 className="font-bold text-slate-900">Add academic year</h2><p className="mb-4 mt-1 text-xs text-slate-500">Academic years are required before semesters and exam terms can be created.</p>
          <form className="space-y-3" onSubmit={(event) => void save('year', event, async () => { const collegeId = getStoredUser()?.collegeId; await apiClient.post('/api/v1/academic-years', { collegeId, yearName: yearForm.yearName.trim(), startDate: yearForm.startDate, endDate: yearForm.endDate, isCurrent: false }); setYearForm({ yearName: '', startDate: '', endDate: '' }); }, 'Academic year added.') }>
            <label className={labelClass}>Academic year label<input required maxLength={50} placeholder="2026-2027" className={fieldClass} value={yearForm.yearName} onChange={(e) => setYearForm({ ...yearForm, yearName: e.target.value })} /></label>
            <div className="grid gap-3 sm:grid-cols-2"><label className={labelClass}>Starts<input required type="date" className={fieldClass} value={yearForm.startDate} onChange={(e) => setYearForm({ ...yearForm, startDate: e.target.value })} /></label><label className={labelClass}>Ends<input required type="date" className={fieldClass} value={yearForm.endDate} onChange={(e) => setYearForm({ ...yearForm, endDate: e.target.value })} /></label></div>
            <button disabled={saving === 'year'} className="rounded-lg bg-indigo-600 px-4 py-2 text-sm font-bold text-white disabled:opacity-50">{saving === 'year' ? 'Saving…' : 'Add academic year'}</button>
          </form>
        </section>

        <section className="rounded-2xl border border-slate-200 bg-white p-5">
          <h2 className="font-bold text-slate-900">Add semester</h2><p className="mb-4 mt-1 text-xs text-slate-500">Semesters connect a program to an academic year and feed class/section creation.</p>
          <form className="space-y-3" onSubmit={(event) => void save('semester', event, async () => { await apiClient.post('/api/v1/semesters', { programId: Number(semesterForm.programId), academicYearId: Number(semesterForm.academicYearId), semesterNumber: Number(semesterForm.semesterNumber), termType: semesterForm.termType, startDate: semesterForm.startDate || null, endDate: semesterForm.endDate || null }); }, 'Semester added.') }>
            <label className={labelClass}>Program<select required className={fieldClass} value={semesterForm.programId} onChange={(e) => setSemesterForm({ ...semesterForm, programId: e.target.value })}><option value="">Select program</option>{programs.map((p) => <option key={p.id} value={p.id}>{p.code} · {p.name}</option>)}</select></label>
            <div className="grid gap-3 sm:grid-cols-2"><label className={labelClass}>Academic year<select required className={fieldClass} value={semesterForm.academicYearId} onChange={(e) => setSemesterForm({ ...semesterForm, academicYearId: e.target.value })}><option value="">Select academic year</option>{years.map((y) => <option key={y.id} value={y.id}>{y.yearName}</option>)}</select></label><label className={labelClass}>Semester number<input required type="number" min="1" className={fieldClass} value={semesterForm.semesterNumber} onChange={(e) => setSemesterForm({ ...semesterForm, semesterNumber: e.target.value })} /></label></div>
            <label className={labelClass}>Term<select className={fieldClass} value={semesterForm.termType} onChange={(e) => setSemesterForm({ ...semesterForm, termType: e.target.value })}><option value="ODD">Odd</option><option value="EVEN">Even</option><option value="SUMMER">Summer</option></select></label>
            <div className="grid gap-3 sm:grid-cols-2"><label className={labelClass}>Starts<input type="date" className={fieldClass} value={semesterForm.startDate} onChange={(e) => setSemesterForm({ ...semesterForm, startDate: e.target.value })} /></label><label className={labelClass}>Ends<input type="date" className={fieldClass} value={semesterForm.endDate} onChange={(e) => setSemesterForm({ ...semesterForm, endDate: e.target.value })} /></label></div>
            <button disabled={saving === 'semester' || !programs.length || !years.length} className="rounded-lg bg-indigo-600 px-4 py-2 text-sm font-bold text-white disabled:opacity-50">{saving === 'semester' ? 'Saving…' : 'Add semester'}</button>
          </form>
        </section>
      </div>
    </main>
  );
}
