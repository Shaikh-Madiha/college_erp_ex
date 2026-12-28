'use client';

import React, { useState, useEffect, useCallback } from 'react';
import {
  Award,
  PlusCircle,
  Calculator,
  CheckCircle2,
  Lock,
  Unlock,
  Send,
  SlidersHorizontal,
  AlertTriangle,
  Calendar,
  X,
} from 'lucide-react';
import apiClient from '@/lib/api';
import StatCard from '@/components/shared/StatCard';
import { getActiveRole, getStoredUser, ROLE_DEPARTMENT_ADMIN } from '@/lib/auth';
import {
  ExamTerm,
  CourseExam,
  ExamStats,
  Course,
  Program,
  AcademicYear,
  GradingRule,
  StudentSgpa,
} from '@/lib/types';

type TabKey = 'schedule' | 'sgpa' | 'grading';

export default function AdminExamsPage() {
  const [activeTab, setActiveTab] = useState<TabKey>('schedule');
  const [collegeId, setCollegeId] = useState<number | undefined>(undefined);
  const [stats, setStats] = useState<ExamStats | null>(null);
  const [terms, setTerms] = useState<ExamTerm[]>([]);
  const [selectedTermId, setSelectedTermId] = useState<string>('');
  const [courseExams, setCourseExams] = useState<CourseExam[]>([]);
  const [courses, setCourses] = useState<Course[]>([]);
  const [programs, setPrograms] = useState<Program[]>([]);
  const [academicYears, setAcademicYears] = useState<AcademicYear[]>([]);
  const [gradingRules, setGradingRules] = useState<GradingRule[]>([]);
  const [sgpaResults, setSgpaResults] = useState<StudentSgpa[]>([]);
  const [loading, setLoading] = useState(true);
  const [banner, setBanner] = useState<{ type: 'success' | 'error'; text: string } | null>(null);
  const [departmentAdmin, setDepartmentAdmin] = useState(false);

  useEffect(() => { setDepartmentAdmin(getActiveRole() === ROLE_DEPARTMENT_ADMIN); }, []);

  const [showTermModal, setShowTermModal] = useState(false);
  const [termForm, setTermForm] = useState({
    name: '',
    academicYearId: '',
    termType: 'END_TERM',
    startDate: '',
    endDate: '',
  });

  const [showCourseExamModal, setShowCourseExamModal] = useState(false);
  const [ceForm, setCeForm] = useState({
    examTermId: '',
    courseId: '',
    maxMarks: '100',
    passingMarks: '40',
    examDate: '',
    weightage: '100',
    isNonGraded: false,
  });

  const [sgpaForm, setSgpaForm] = useState({
    programId: '',
    academicYearId: '',
    semesterNumber: '1',
  });
  const [submitting, setSubmitting] = useState(false);

  const showNotice = (type: 'success' | 'error', text: string) => {
    setBanner({ type, text });
    setTimeout(() => setBanner(null), 5000);
  };

  const loadBaseData = useCallback(async (cid?: number) => {
    if (getActiveRole() === ROLE_DEPARTMENT_ADMIN) {
      setLoading(false);
      return;
    }
    setLoading(true);
    try {
      const params = cid ? { collegeId: cid } : {};
      const [statsRes, termsRes, courseRes, progRes, ayRes, rulesRes] = await Promise.all([
        apiClient.get('/api/v1/exams/stats', { params }).catch(() => null),
        apiClient.get('/api/v1/exams/terms', { params }).catch(() => null),
        apiClient.get('/api/v1/academic/subjects', { params: { ...params, size: 100 } }).catch(() => null),
        apiClient.get('/api/v1/programs', { params: { ...params, size: 100 } }).catch(() => null),
        apiClient.get('/api/v1/academic-years', { params }).catch(() => null),
        apiClient.get('/api/v1/exams/grading-rules', { params }).catch(() => null),
      ]);

      if (statsRes?.data?.data) setStats(statsRes.data.data);
      const loadedTerms: ExamTerm[] = termsRes?.data?.data || [];
      setTerms(loadedTerms);
      if (loadedTerms.length > 0 && !selectedTermId) {
        setSelectedTermId(String(loadedTerms[0].id));
      }
      setCourses(Array.isArray(courseRes?.data?.data?.content) ? courseRes.data.data.content : []);
      setPrograms(Array.isArray(progRes?.data?.data?.content) ? progRes.data.data.content : []);
      setAcademicYears(ayRes?.data?.data || []);
      setGradingRules(rulesRes?.data?.data || []);
    } finally {
      setLoading(false);
    }
  }, [selectedTermId]);

  useEffect(() => {
    const user = getStoredUser();
    setCollegeId(user?.collegeId);
    loadBaseData(user?.collegeId);
  }, [loadBaseData]);

  const loadCourseExams = useCallback(async (termId: string) => {
    if (!termId) {
      setCourseExams([]);
      return;
    }
    try {
      const res = await apiClient.get('/api/v1/exams/course-exams', {
        params: { examTermId: Number(termId) },
      });
      setCourseExams(res.data?.data || []);
    } catch {
      setCourseExams([]);
    }
  }, []);

  useEffect(() => {
    if (selectedTermId) {
      loadCourseExams(selectedTermId);
    }
  }, [selectedTermId, loadCourseExams]);

  const handleCreateTerm = async (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      const res = await apiClient.post('/api/v1/exams/terms', {
        collegeId,
        academicYearId: Number(termForm.academicYearId),
        name: termForm.name,
        termType: termForm.termType,
        startDate: termForm.startDate || undefined,
        endDate: termForm.endDate || undefined,
      });
      const created: ExamTerm = res.data?.data;
      setShowTermModal(false);
      setTermForm({ name: '', academicYearId: '', termType: 'END_TERM', startDate: '', endDate: '' });
      if (created?.id) setSelectedTermId(String(created.id));
      showNotice('success', 'Exam term scheduled.');
      loadBaseData(collegeId);
    } catch (err: unknown) {
      const msg = (err as { response?: { data?: { message?: string } } })?.response?.data?.message || 'Failed to create exam term';
      showNotice('error', msg);
    } finally {
      setSubmitting(false);
    }
  };

  const handleCreateCourseExam = async (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      await apiClient.post('/api/v1/exams/course-exams', {
        examTermId: Number(ceForm.examTermId || selectedTermId),
        courseId: Number(ceForm.courseId),
        maxMarks: Number(ceForm.maxMarks),
        passingMarks: Number(ceForm.passingMarks),
        examDate: ceForm.examDate || undefined,
        weightage: Number(ceForm.weightage),
        isNonGraded: ceForm.isNonGraded,
      });
      setShowCourseExamModal(false);
      showNotice('success', 'Course exam mapped and scheduled.');
      loadCourseExams(selectedTermId);
      loadBaseData(collegeId);
    } catch (err: unknown) {
      const msg = (err as { response?: { data?: { message?: string } } })?.response?.data?.message || 'Failed to schedule course exam';
      showNotice('error', msg);
    } finally {
      setSubmitting(false);
    }
  };

  const triggerWorkflow = async (courseExamId: number, action: 'submit' | 'moderate' | 'approve' | 'publish' | 'reopen') => {
    try {
      await apiClient.post(`/api/v1/exams/course-exams/${courseExamId}/${action}`, action === 'moderate' ? {} : undefined);
      showNotice('success', `Course exam transitioned via ${action.toUpperCase()}.`);
      loadCourseExams(selectedTermId);
    } catch (err: unknown) {
      const msg = (err as { response?: { data?: { message?: string } } })?.response?.data?.message || `Action ${action} failed`;
      showNotice('error', msg);
    }
  };

  const handleCalculateSgpa = async (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      const res = await apiClient.post('/api/v1/exams/sgpa/calculate', null, {
        params: {
          programId: Number(sgpaForm.programId),
          academicYearId: Number(sgpaForm.academicYearId),
          semesterNumber: Number(sgpaForm.semesterNumber),
        },
      });
      const list: StudentSgpa[] = res.data?.data || [];
      setSgpaResults(list);
      showNotice('success', `Computed SGPA/CGPA for ${list.length} student(s).`);
      loadBaseData(collegeId);
    } catch (err: unknown) {
      const msg = (err as { response?: { data?: { message?: string } } })?.response?.data?.message || 'SGPA calculation failed';
      showNotice('error', msg);
    } finally {
      setSubmitting(false);
    }
  };

  const handleSaveGradingRules = async () => {
    setSubmitting(true);
    try {
      const res = await apiClient.put('/api/v1/exams/grading-rules', {
        collegeId,
        rules: gradingRules,
      });
      setGradingRules(res.data?.data || gradingRules);
      showNotice('success', 'Institutional grading scale rules saved.');
    } catch (err: unknown) {
      const msg = (err as { response?: { data?: { message?: string } } })?.response?.data?.message || 'Failed to save grading rules';
      showNotice('error', msg);
    } finally {
      setSubmitting(false);
    }
  };

  if (departmentAdmin) {
    return <div role="alert" className="rounded-2xl border border-amber-200 bg-amber-50 p-5 text-sm text-amber-950"><h1 className="font-semibold">Department examination data is unavailable</h1><p className="mt-1 text-amber-900">The existing exam APIs do not provide a verified department-scoped list and aggregate contract. This page is hidden until that scope is enforced.</p></div>;
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <div className="text-xs font-semibold text-indigo-600 uppercase tracking-wider">
            Controller of Examinations
          </div>
          <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight mt-0.5">
            Exams, Moderation, SGPA & Grading Rules
          </h1>
          <p className="text-xs text-slate-500 mt-1">
            Schedule exam cycles, govern Draft → Submit → Moderate → Approve → Publish locks, and calculate cohort SGPA.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <button
            onClick={() => setShowTermModal(true)}
            className="px-3.5 py-2 rounded-xl bg-white border border-slate-200 hover:bg-slate-50 text-slate-700 text-xs font-bold flex items-center gap-1.5"
          >
            <Calendar className="w-4 h-4 text-indigo-600" />
            <span>New Exam Term</span>
          </button>
          <button
            onClick={() => {
              setCeForm((prev) => ({ ...prev, examTermId: selectedTermId }));
              setShowCourseExamModal(true);
            }}
            className="px-3.5 py-2 rounded-xl bg-indigo-600 hover:bg-indigo-700 text-white text-xs font-bold shadow-sm shadow-indigo-600/20 flex items-center gap-1.5"
          >
            <PlusCircle className="w-4 h-4" />
            <span>Schedule Course Exam</span>
          </button>
        </div>
      </div>

      {banner && (
        <div
          className={`p-3.5 rounded-xl border text-xs flex items-center gap-2 ${
            banner.type === 'success'
              ? 'bg-emerald-50 text-emerald-800 border-emerald-200'
              : 'bg-rose-50 text-rose-800 border-rose-200'
          }`}
        >
          {banner.type === 'success' ? (
            <CheckCircle2 className="w-4 h-4 text-emerald-600 flex-shrink-0" />
          ) : (
            <AlertTriangle className="w-4 h-4 text-rose-600 flex-shrink-0" />
          )}
          <span>{banner.text}</span>
        </div>
      )}

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <StatCard title="Exam Terms" value={stats?.totalExamTerms ?? terms.length} subtitle="Configured cycles" icon={Calendar} color="indigo" />
        <StatCard title="Course Exams" value={stats?.totalCourseExams ?? courseExams.length} subtitle={`${stats?.totalMarksRecorded ?? 0} mark(s) recorded`} icon={Award} color="sky" />
        <StatCard title="Average SGPA" value={stats?.averageSgpa != null ? Number(stats.averageSgpa).toFixed(2) : '0.00'} subtitle={`${stats?.totalSgpaEvaluated ?? 0} evaluated`} icon={Calculator} color="emerald" />
        <StatCard title="Pass Rate" value={`${Number(stats?.overallPassPercentage ?? 0).toFixed(1)}%`} subtitle="Published & evaluated cohorts" icon={CheckCircle2} color="amber" />
      </div>

      {/* Tabs */}
      <div className="flex items-center gap-2 border-b border-slate-200">
        {[
          { key: 'schedule', label: 'Exam Schedule & Approval Workflow' },
          { key: 'sgpa', label: 'Cohort SGPA Engine' },
          { key: 'grading', label: 'Grading Scale Rules' },
        ].map((t) => (
          <button
            key={t.key}
            onClick={() => setActiveTab(t.key as TabKey)}
            className={`px-4 py-2.5 text-xs font-bold border-b-2 transition-colors ${
              activeTab === t.key
                ? 'border-indigo-600 text-indigo-700'
                : 'border-transparent text-slate-500 hover:text-slate-800'
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>

      {/* Tab 1: Schedule & Workflow */}
      {activeTab === 'schedule' && (
        <div className="bg-white rounded-2xl border border-slate-200/80 shadow-xs overflow-hidden">
          <div className="p-4 border-b border-slate-100 flex flex-wrap items-center justify-between gap-3">
            <span className="text-xs font-bold text-slate-800 uppercase tracking-wider">
              Scheduled Subject Exams & Result Publication Gate
            </span>
            <select
              value={selectedTermId}
              onChange={(e) => setSelectedTermId(e.target.value)}
              className="px-3 py-1.5 bg-slate-50 border border-slate-200 rounded-xl text-xs font-semibold text-slate-700"
            >
              {terms.length === 0 && <option value="">No Exam Terms</option>}
              {terms.map((t) => (
                <option key={t.id} value={t.id}>
                  {t.name} ({t.termType})
                </option>
              ))}
            </select>
          </div>

          {loading ? (
            <div className="p-8 text-center text-xs text-slate-500">Loading exam schedule...</div>
          ) : courseExams.length === 0 ? (
            <div className="p-8 text-center text-xs text-slate-500">
              No course exams scheduled for this term yet.
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs text-slate-600">
                <thead className="bg-slate-50 text-[11px] font-semibold text-slate-500 uppercase tracking-wider border-b border-slate-100">
                  <tr>
                    <th className="px-4 py-3">Course</th>
                    <th className="px-4 py-3">Exam Date</th>
                    <th className="px-4 py-3">Marks / Weight</th>
                    <th className="px-4 py-3">Type</th>
                    <th className="px-4 py-3">Workflow Status</th>
                    <th className="px-4 py-3 text-right">Workflow Transitions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {courseExams.map((ce) => (
                    <tr key={ce.id}>
                      <td className="px-4 py-3">
                        <div className="font-bold text-slate-900">
                          {ce.courseCode} · {ce.courseName}
                        </div>
                        <div className="text-[11px] text-slate-400">
                          Sem {ce.semesterNumber ?? '—'} · {ce.credits} Credits
                        </div>
                      </td>
                      <td className="px-4 py-3 font-mono">{ce.examDate || 'TBD'}</td>
                      <td className="px-4 py-3 font-mono">
                        {ce.passingMarks}/{ce.maxMarks} ({ce.weightage}%)
                      </td>
                      <td className="px-4 py-3">
                        <span className="px-2 py-0.5 rounded bg-slate-100 text-[10px] font-bold">
                          {ce.isNonGraded ? 'Non-Graded (P/NP)' : 'Graded'}
                        </span>
                      </td>
                      <td className="px-4 py-3">
                        <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-[10px] font-bold bg-indigo-50 text-indigo-700 border border-indigo-200">
                          {ce.isLocked && <Lock className="w-3 h-3" />}
                          <span>{ce.resultStatus || 'DRAFT'}</span>
                        </span>
                      </td>
                      <td className="px-4 py-3 text-right space-x-1 whitespace-nowrap">
                        {!ce.isLocked && (
                          <>
                            <button
                              onClick={() => triggerWorkflow(ce.id, 'moderate')}
                              className="px-2.5 py-1 rounded-lg bg-amber-50 hover:bg-amber-100 text-amber-800 text-[11px] font-semibold inline-flex items-center gap-1"
                            >
                              <SlidersHorizontal className="w-3 h-3" />
                              <span>Moderate</span>
                            </button>
                            <button
                              onClick={() => triggerWorkflow(ce.id, 'approve')}
                              className="px-2.5 py-1 rounded-lg bg-indigo-600 hover:bg-indigo-700 text-white text-[11px] font-bold inline-flex items-center gap-1"
                            >
                              <Lock className="w-3 h-3" />
                              <span>Approve & Lock</span>
                            </button>
                          </>
                        )}
                        {ce.resultStatus === 'APPROVED' && (
                          <button
                            onClick={() => triggerWorkflow(ce.id, 'publish')}
                            className="px-2.5 py-1 rounded-lg bg-emerald-600 hover:bg-emerald-700 text-white text-[11px] font-bold inline-flex items-center gap-1"
                          >
                            <Send className="w-3 h-3" />
                            <span>Publish</span>
                          </button>
                        )}
                        {ce.isLocked && (
                          <button
                            onClick={() => triggerWorkflow(ce.id, 'reopen')}
                            className="px-2.5 py-1 rounded-lg bg-slate-100 hover:bg-slate-200 text-slate-700 text-[11px] font-semibold inline-flex items-center gap-1"
                          >
                            <Unlock className="w-3 h-3" />
                            <span>Reopen</span>
                          </button>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      )}

      {/* Tab 2: Cohort SGPA */}
      {activeTab === 'sgpa' && (
        <div className="space-y-6">
          <form onSubmit={handleCalculateSgpa} className="bg-white rounded-2xl border border-slate-200/80 p-5 grid grid-cols-1 sm:grid-cols-4 gap-4 items-end">
            <div>
              <label className="block text-[11px] font-bold text-slate-600 mb-1">Program</label>
              <select
                required
                value={sgpaForm.programId}
                onChange={(e) => setSgpaForm({ ...sgpaForm, programId: e.target.value })}
                className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs"
              >
                <option value="">Select Program</option>
                {programs.map((p) => (
                  <option key={p.id} value={p.id}>
                    {p.code} - {p.name}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="block text-[11px] font-bold text-slate-600 mb-1">Academic Year</label>
              <select
                required
                value={sgpaForm.academicYearId}
                onChange={(e) => setSgpaForm({ ...sgpaForm, academicYearId: e.target.value })}
                className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs"
              >
                <option value="">Select Year</option>
                {academicYears.map((ay) => (
                  <option key={ay.id} value={ay.id}>
                    {ay.yearName}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="block text-[11px] font-bold text-slate-600 mb-1">Semester</label>
              <input
                type="number"
                min={1}
                max={12}
                required
                value={sgpaForm.semesterNumber}
                onChange={(e) => setSgpaForm({ ...sgpaForm, semesterNumber: e.target.value })}
                className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs"
              />
            </div>
            <button
              disabled={submitting}
              type="submit"
              className="px-4 py-2 bg-indigo-600 hover:bg-indigo-700 text-white rounded-xl text-xs font-bold flex items-center justify-center gap-1.5"
            >
              <Calculator className="w-4 h-4" />
              <span>{submitting ? 'Computing...' : 'Compute Cohort SGPA'}</span>
            </button>
          </form>

          {sgpaResults.length > 0 && (
            <div className="bg-white rounded-2xl border border-slate-200/80 overflow-x-auto">
              <table className="w-full text-left text-xs text-slate-600">
                <thead className="bg-slate-50 text-[11px] font-semibold text-slate-500 uppercase border-b border-slate-100">
                  <tr>
                    <th className="px-4 py-3">Student</th>
                    <th className="px-4 py-3">Credits (Earned/Total)</th>
                    <th className="px-4 py-3">SGPA</th>
                    <th className="px-4 py-3">CGPA</th>
                    <th className="px-4 py-3">Result</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {sgpaResults.map((r) => (
                    <tr key={r.id}>
                      <td className="px-4 py-3">
                        <div className="font-bold text-slate-900">{r.studentName}</div>
                        <div className="text-[11px] font-mono text-slate-500">{r.enrolmentNo}</div>
                      </td>
                      <td className="px-4 py-3 font-mono">{r.earnedCredits} / {r.totalCredits}</td>
                      <td className="px-4 py-3 font-mono font-bold text-indigo-700">{Number(r.sgpa).toFixed(2)}</td>
                      <td className="px-4 py-3 font-mono font-bold text-slate-900">{Number(r.cgpa).toFixed(2)}</td>
                      <td className="px-4 py-3 font-bold">{r.status}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      )}

      {/* Tab 3: Grading Scale Rules */}
      {activeTab === 'grading' && (
        <div className="bg-white rounded-2xl border border-slate-200/80 p-5 space-y-4">
          <div className="flex items-center justify-between">
            <div>
              <h2 className="text-xs font-bold text-slate-800 uppercase tracking-wider">
                Configurable Grading Scale (Percentage → Grade Point)
              </h2>
              <p className="text-[11px] text-slate-500 mt-0.5">
                Customize grade boundaries for your college (defaults to UGC 10-point scale).
              </p>
            </div>
            <div className="flex items-center gap-2">
              <button
                onClick={() =>
                  setGradingRules([
                    ...gradingRules,
                    { minPercentage: 0, gradeLetter: 'X', gradePoint: 0, isPassing: false, description: '' },
                  ])
                }
                className="px-3 py-1.5 rounded-xl bg-slate-100 text-slate-700 text-xs font-bold"
              >
                + Add Tier
              </button>
              <button
                disabled={submitting}
                onClick={handleSaveGradingRules}
                className="px-4 py-1.5 rounded-xl bg-indigo-600 text-white text-xs font-bold"
              >
                {submitting ? 'Saving...' : 'Save Grading Rules'}
              </button>
            </div>
          </div>

          <div className="space-y-2">
            {gradingRules.map((rule, idx) => (
              <div key={idx} className="grid grid-cols-2 sm:grid-cols-5 gap-2 items-center p-2.5 rounded-xl bg-slate-50 border border-slate-200/70">
                <input
                  type="number"
                  min={0}
                  max={100}
                  value={rule.minPercentage}
                  onChange={(e) => {
                    const next = [...gradingRules];
                    next[idx].minPercentage = Number(e.target.value);
                    setGradingRules(next);
                  }}
                  className="px-2.5 py-1.5 bg-white border border-slate-200 rounded-lg text-xs font-mono"
                  placeholder="Min %"
                />
                <input
                  value={rule.gradeLetter}
                  onChange={(e) => {
                    const next = [...gradingRules];
                    next[idx].gradeLetter = e.target.value;
                    setGradingRules(next);
                  }}
                  className="px-2.5 py-1.5 bg-white border border-slate-200 rounded-lg text-xs font-bold"
                  placeholder="Grade"
                />
                <input
                  type="number"
                  min={0}
                  max={10}
                  value={rule.gradePoint}
                  onChange={(e) => {
                    const next = [...gradingRules];
                    next[idx].gradePoint = Number(e.target.value);
                    setGradingRules(next);
                  }}
                  className="px-2.5 py-1.5 bg-white border border-slate-200 rounded-lg text-xs font-mono"
                  placeholder="Points"
                />
                <label className="flex items-center gap-2 text-xs font-semibold text-slate-700">
                  <input
                    type="checkbox"
                    checked={rule.isPassing}
                    onChange={(e) => {
                      const next = [...gradingRules];
                      next[idx].isPassing = e.target.checked;
                      setGradingRules(next);
                    }}
                  />
                  <span>Passing</span>
                </label>
                <input
                  value={rule.description || ''}
                  onChange={(e) => {
                    const next = [...gradingRules];
                    next[idx].description = e.target.value;
                    setGradingRules(next);
                  }}
                  className="px-2.5 py-1.5 bg-white border border-slate-200 rounded-lg text-xs"
                  placeholder="Description"
                />
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Modal: Create Exam Term */}
      {showTermModal && (
        <div className="fixed inset-0 z-50 bg-slate-900/50 flex items-center justify-center p-4">
          <form onSubmit={handleCreateTerm} className="bg-white rounded-2xl max-w-md w-full p-6 space-y-4 shadow-xl">
            <div className="flex items-center justify-between">
              <h3 className="text-sm font-bold text-slate-900">Create Exam Term</h3>
              <button type="button" onClick={() => setShowTermModal(false)}>
                <X className="w-4 h-4 text-slate-400" />
              </button>
            </div>
            <input
              required
              placeholder="Term Name (e.g. End-Term Spring 2027)"
              value={termForm.name}
              onChange={(e) => setTermForm({ ...termForm, name: e.target.value })}
              className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs"
            />
            <select
              required
              value={termForm.academicYearId}
              onChange={(e) => setTermForm({ ...termForm, academicYearId: e.target.value })}
              className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs"
            >
              <option value="">Select Academic Year</option>
              {academicYears.map((ay) => (
                <option key={ay.id} value={ay.id}>
                  {ay.yearName}
                </option>
              ))}
            </select>
            <select
              value={termForm.termType}
              onChange={(e) => setTermForm({ ...termForm, termType: e.target.value })}
              className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs"
            >
              <option value="INTERNAL">INTERNAL</option>
              <option value="MID_TERM">MID_TERM</option>
              <option value="END_TERM">END_TERM</option>
              <option value="PRACTICAL">PRACTICAL</option>
            </select>
            <div className="grid grid-cols-2 gap-3">
              <input
                type="date"
                value={termForm.startDate}
                onChange={(e) => setTermForm({ ...termForm, startDate: e.target.value })}
                className="px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs"
              />
              <input
                type="date"
                value={termForm.endDate}
                onChange={(e) => setTermForm({ ...termForm, endDate: e.target.value })}
                className="px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs"
              />
            </div>
            <div className="flex justify-end gap-2">
              <button type="button" onClick={() => setShowTermModal(false)} className="px-4 py-2 text-xs font-semibold text-slate-600">
                Cancel
              </button>
              <button disabled={submitting} type="submit" className="px-4 py-2 bg-indigo-600 text-white rounded-xl text-xs font-bold">
                {submitting ? 'Creating...' : 'Create Term'}
              </button>
            </div>
          </form>
        </div>
      )}

      {/* Modal: Schedule Course Exam */}
      {showCourseExamModal && (
        <div className="fixed inset-0 z-50 bg-slate-900/50 flex items-center justify-center p-4">
          <form onSubmit={handleCreateCourseExam} className="bg-white rounded-2xl max-w-md w-full p-6 space-y-4 shadow-xl">
            <div className="flex items-center justify-between">
              <h3 className="text-sm font-bold text-slate-900">Schedule Course Exam</h3>
              <button type="button" onClick={() => setShowCourseExamModal(false)}>
                <X className="w-4 h-4 text-slate-400" />
              </button>
            </div>
            <select
              required
              value={ceForm.examTermId}
              onChange={(e) => setCeForm({ ...ceForm, examTermId: e.target.value })}
              className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs"
            >
              <option value="">Select Exam Term</option>
              {terms.map((t) => (
                <option key={t.id} value={t.id}>
                  {t.name}
                </option>
              ))}
            </select>
            <select
              required
              value={ceForm.courseId}
              onChange={(e) => setCeForm({ ...ceForm, courseId: e.target.value })}
              className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs"
            >
              <option value="">Select Course / Subject</option>
              {courses.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.code} - {c.name} (Sem {c.semesterNumber})
                </option>
              ))}
            </select>
            <div className="grid grid-cols-3 gap-2">
              <input
                type="number"
                required
                min={1}
                placeholder="Max Marks"
                value={ceForm.maxMarks}
                onChange={(e) => setCeForm({ ...ceForm, maxMarks: e.target.value })}
                className="px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs"
              />
              <input
                type="number"
                required
                min={1}
                placeholder="Pass Marks"
                value={ceForm.passingMarks}
                onChange={(e) => setCeForm({ ...ceForm, passingMarks: e.target.value })}
                className="px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs"
              />
              <input
                type="number"
                required
                min={1}
                max={100}
                placeholder="Weight %"
                value={ceForm.weightage}
                onChange={(e) => setCeForm({ ...ceForm, weightage: e.target.value })}
                className="px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs"
              />
            </div>
            <input
              type="date"
              value={ceForm.examDate}
              onChange={(e) => setCeForm({ ...ceForm, examDate: e.target.value })}
              className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs"
            />
            <label className="flex items-center gap-2 text-xs font-semibold text-slate-700">
              <input
                type="checkbox"
                checked={ceForm.isNonGraded}
                onChange={(e) => setCeForm({ ...ceForm, isNonGraded: e.target.checked })}
              />
              <span>Non-graded mandatory course (Pass/Fail only, excluded from SGPA)</span>
            </label>
            <div className="flex justify-end gap-2">
              <button type="button" onClick={() => setShowCourseExamModal(false)} className="px-4 py-2 text-xs font-semibold text-slate-600">
                Cancel
              </button>
              <button disabled={submitting} type="submit" className="px-4 py-2 bg-indigo-600 text-white rounded-xl text-xs font-bold">
                {submitting ? 'Scheduling...' : 'Schedule Exam'}
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
}
