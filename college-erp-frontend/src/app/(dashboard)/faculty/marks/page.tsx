'use client';

import React, { useState, useEffect, useCallback } from 'react';
import {
  Save,
  CheckCircle2,
  Send,
  Lock,
  AlertTriangle,
  Award,
} from 'lucide-react';
import apiClient from '@/lib/api';
import { getStoredUser } from '@/lib/auth';
import { ExamTerm, CourseExam, StudentExamMark, Student } from '@/lib/types';

interface MarkRow {
  studentId: number;
  enrolmentNo: string;
  rollNumber: string;
  name: string;
  marksObtained: number;
  isAbsent: boolean;
  moderatedMarks: string;
  gradePoint: number;
  gradeLetter: string;
  remarks: string;
}

export default function FacultyMarksPage() {
  const [terms, setTerms] = useState<ExamTerm[]>([]);
  const [selectedTermId, setSelectedTermId] = useState<string>('');
  const [courseExams, setCourseExams] = useState<CourseExam[]>([]);
  const [selectedCourseExamId, setSelectedCourseExamId] = useState<string>('');
  const [rows, setRows] = useState<MarkRow[]>([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [banner, setBanner] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  const selectedCourseExam = courseExams.find((ce) => String(ce.id) === selectedCourseExamId);

  const showNotice = (type: 'success' | 'error', text: string) => {
    setBanner({ type, text });
    setTimeout(() => setBanner(null), 5000);
  };

  useEffect(() => {
    const user = getStoredUser();
    const params = user?.collegeId ? { collegeId: user.collegeId } : {};
    apiClient
      .get('/api/v1/exams/terms', { params })
      .then((res) => {
        const list: ExamTerm[] = res.data?.data || [];
        setTerms(list);
        if (list.length > 0) {
          setSelectedTermId(String(list[0].id));
        } else {
          setLoading(false);
        }
      })
      .catch(() => setLoading(false));
  }, []);

  useEffect(() => {
    if (!selectedTermId) return;
    setLoading(true);
    apiClient
      .get('/api/v1/exams/course-exams', { params: { examTermId: Number(selectedTermId) } })
      .then((res) => {
        const list: CourseExam[] = res.data?.data || [];
        setCourseExams(list);
        if (list.length > 0) {
          setSelectedCourseExamId(String(list[0].id));
        } else {
          setSelectedCourseExamId('');
          setRows([]);
          setLoading(false);
        }
      })
      .catch(() => {
        setCourseExams([]);
        setLoading(false);
      });
  }, [selectedTermId]);

  const loadMarksRoster = useCallback(async (ce: CourseExam) => {
    setLoading(true);
    try {
      const user = getStoredUser();
      const [marksRes, stuRes] = await Promise.all([
        apiClient.get('/api/v1/exams/marks', { params: { courseExamId: ce.id } }).catch(() => null),
        apiClient.get('/api/v1/students', {
          params: { ...(user?.collegeId ? { collegeId: user.collegeId } : {}), size: 100 },
        }).catch(() => null),
      ]);

      const existingMarks: StudentExamMark[] = marksRes?.data?.data || [];
      const students: Student[] = stuRes?.data?.data?.content || [];
      const markByStudent = new Map<number, StudentExamMark>();
      existingMarks.forEach((m) => markByStudent.set(m.studentId, m));

      const filteredStudents = ce.semesterNumber
        ? students.filter((s) => s.currentSemester === ce.semesterNumber)
        : students;
      const rosterSource = filteredStudents.length > 0 ? filteredStudents : students;

      const merged: MarkRow[] = rosterSource.map((s) => {
        const existing = markByStudent.get(s.id);
        return {
          studentId: s.id,
          enrolmentNo: s.enrolmentNo,
          rollNumber: s.rollNumber || '—',
          name: `${s.firstName} ${s.lastName || ''}`.trim(),
          marksObtained: existing ? Number(existing.marksObtained) : 0,
          isAbsent: existing ? Boolean(existing.isAbsent) : false,
          moderatedMarks: existing?.moderatedMarks != null ? String(existing.moderatedMarks) : '',
          gradePoint: existing?.gradePoint ?? 0,
          gradeLetter: existing?.gradeLetter || '—',
          remarks: existing?.remarks || '',
        };
      });

      // Include any students present in marks even if filtered out
      existingMarks.forEach((m) => {
        if (!merged.some((r) => r.studentId === m.studentId)) {
          merged.push({
            studentId: m.studentId,
            enrolmentNo: m.studentEnrolmentNo || '—',
            rollNumber: m.studentRollNumber || '—',
            name: m.studentName || `Student #${m.studentId}`,
            marksObtained: Number(m.marksObtained),
            isAbsent: Boolean(m.isAbsent),
            moderatedMarks: m.moderatedMarks != null ? String(m.moderatedMarks) : '',
            gradePoint: m.gradePoint,
            gradeLetter: m.gradeLetter,
            remarks: m.remarks || '',
          });
        }
      });

      setRows(merged);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    if (selectedCourseExam) {
      loadMarksRoster(selectedCourseExam);
    }
  }, [selectedCourseExam, loadMarksRoster]);

  const updateRow = (studentId: number, patch: Partial<MarkRow>) => {
    setRows((prev) => prev.map((r) => (r.studentId === studentId ? { ...r, ...patch } : r)));
  };

  const handleSaveMarks = async () => {
    if (!selectedCourseExam) return;
    setSaving(true);
    try {
      const res = await apiClient.post('/api/v1/exams/marks/bulk', {
        courseExamId: selectedCourseExam.id,
        entries: rows.map((r) => ({
          studentId: r.studentId,
          marksObtained: r.isAbsent ? 0 : Number(r.marksObtained),
          isAbsent: r.isAbsent,
          moderatedMarks: r.moderatedMarks !== '' ? Number(r.moderatedMarks) : undefined,
          remarks: r.remarks || undefined,
        })),
      });
      const saved: StudentExamMark[] = res.data?.data || [];
      const savedMap = new Map(saved.map((m) => [m.studentId, m]));
      setRows((prev) =>
        prev.map((r) => {
          const m = savedMap.get(r.studentId);
          return m ? { ...r, gradeLetter: m.gradeLetter, gradePoint: m.gradePoint } : r;
        })
      );
      showNotice('success', `Saved marks for ${saved.length} student(s).`);
    } catch (err: unknown) {
      const msg = (err as { response?: { data?: { message?: string } } })?.response?.data?.message || 'Failed to save marks';
      showNotice('error', msg);
    } finally {
      setSaving(false);
    }
  };

  const handleSubmitForModeration = async () => {
    if (!selectedCourseExam) return;
    setSaving(true);
    try {
      const res = await apiClient.post(`/api/v1/exams/course-exams/${selectedCourseExam.id}/submit`);
      const updated: CourseExam = res.data?.data;
      setCourseExams((prev) => prev.map((ce) => (ce.id === updated.id ? updated : ce)));
      showNotice('success', 'Marks submitted for moderation & administrative approval.');
    } catch (err: unknown) {
      const msg = (err as { response?: { data?: { message?: string } } })?.response?.data?.message || 'Submission failed';
      showNotice('error', msg);
    } finally {
      setSaving(false);
    }
  };

  const handleDeclareResult = async () => {
    if (!selectedCourseExam) return;
    setSaving(true);
    try {
      if (!selectedCourseExam.isLocked && rows.length > 0) {
        await apiClient.post('/api/v1/exams/marks/bulk', {
          courseExamId: selectedCourseExam.id,
          entries: rows.map((r) => ({
            studentId: r.studentId,
            marksObtained: r.isAbsent ? 0 : Number(r.marksObtained),
            isAbsent: r.isAbsent,
            moderatedMarks: r.moderatedMarks !== '' ? Number(r.moderatedMarks) : undefined,
            remarks: r.remarks || undefined,
          })),
        });
      }
      const res = await apiClient.post(`/api/v1/exams/course-exams/${selectedCourseExam.id}/publish`);
      const updated: CourseExam = res.data?.data;
      setCourseExams((prev) => prev.map((ce) => (ce.id === updated.id ? updated : ce)));
      showNotice('success', 'Results declared & SGPA/CGPA updated! Students can now view their declared results on their dashboard.');
    } catch (err: unknown) {
      const msg = (err as { response?: { data?: { message?: string } } })?.response?.data?.message || 'Failed to declare results';
      showNotice('error', msg);
    } finally {
      setSaving(false);
    }
  };

  const isLocked = Boolean(selectedCourseExam?.isLocked);

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
        <div>
          <div className="text-xs font-semibold text-amber-600 uppercase tracking-wider">
            Examination Marks & Workflow
          </div>
          <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight mt-0.5">
            Course Marks Entry & Submission
          </h1>
          <p className="text-xs text-slate-500 mt-1">
            Record marks, flag absentees (AB), preview computed grades, and submit sheets for moderation & approval.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <button
            onClick={handleSaveMarks}
            disabled={saving || isLocked || !selectedCourseExam || rows.length === 0}
            className="px-4 py-2 bg-amber-600 hover:bg-amber-700 disabled:opacity-50 text-white rounded-xl text-xs font-bold shadow-sm shadow-amber-600/20 flex items-center gap-1.5 transition-all"
          >
            <Save className="w-4 h-4" />
            <span>{saving ? 'Saving...' : 'Save Draft Marks'}</span>
          </button>
          {selectedCourseExam && !isLocked && selectedCourseExam.resultStatus === 'DRAFT' && (
            <button
              onClick={handleSubmitForModeration}
              disabled={saving || rows.length === 0}
              className="px-4 py-2 bg-indigo-600 hover:bg-indigo-700 disabled:opacity-50 text-white rounded-xl text-xs font-bold flex items-center gap-1.5"
            >
              <Send className="w-4 h-4" />
              <span>Submit for Moderation</span>
            </button>
          )}
          {selectedCourseExam && selectedCourseExam.resultStatus !== 'PUBLISHED' && (
            <button
              onClick={handleDeclareResult}
              disabled={saving || rows.length === 0}
              className="px-4 py-2 bg-emerald-600 hover:bg-emerald-700 disabled:opacity-50 text-white rounded-xl text-xs font-bold shadow-sm shadow-emerald-600/20 flex items-center gap-1.5"
            >
              <Award className="w-4 h-4" />
              <span>Declare Result</span>
            </button>
          )}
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

      {/* Term & Course Exam Selectors */}
      <div className="bg-white p-4 rounded-2xl border border-slate-200/80 shadow-xs grid grid-cols-1 md:grid-cols-3 gap-4 items-center">
        <div>
          <label className="block text-[11px] font-bold text-slate-500 uppercase mb-1">Exam Term</label>
          <select
            value={selectedTermId}
            onChange={(e) => setSelectedTermId(e.target.value)}
            className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs font-semibold text-slate-800"
          >
            {terms.length === 0 && <option value="">No Exam Terms Scheduled</option>}
            {terms.map((t) => (
              <option key={t.id} value={t.id}>
                {t.name} ({t.termType})
              </option>
            ))}
          </select>
        </div>

        <div>
          <label className="block text-[11px] font-bold text-slate-500 uppercase mb-1">Course Exam</label>
          <select
            value={selectedCourseExamId}
            onChange={(e) => setSelectedCourseExamId(e.target.value)}
            className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs font-semibold text-slate-800"
          >
            {courseExams.length === 0 && <option value="">No Course Exams in Term</option>}
            {courseExams.map((ce) => (
              <option key={ce.id} value={ce.id}>
                {ce.courseCode} - {ce.courseName} (Max {ce.maxMarks})
              </option>
            ))}
          </select>
        </div>

        {selectedCourseExam && (
          <div className="flex items-center justify-between md:justify-end gap-3 text-xs">
            <div className="text-right">
              <div className="text-[11px] text-slate-500">
                Max: <strong className="font-mono">{selectedCourseExam.maxMarks}</strong> · Pass:{' '}
                <strong className="font-mono">{selectedCourseExam.passingMarks}</strong>
                {selectedCourseExam.isNonGraded ? ' · Non-Graded' : ''}
              </div>
              <div className="mt-1 inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full bg-slate-100 text-slate-800 font-bold text-[10px]">
                {isLocked && <Lock className="w-3 h-3 text-rose-600" />}
                <span>Workflow: {selectedCourseExam.resultStatus || 'DRAFT'}</span>
              </div>
            </div>
          </div>
        )}
      </div>

      {/* Marks Grid */}
      <div className="bg-white rounded-2xl border border-slate-200/80 shadow-xs overflow-x-auto">
        {loading ? (
          <div className="p-8 text-center text-xs text-slate-500">Loading examination roster...</div>
        ) : !selectedCourseExam ? (
          <div className="p-8 text-center text-xs text-slate-500 flex flex-col items-center gap-2">
            <Award className="w-6 h-6 text-slate-300" />
            <span>No course exam selected. Ask an Admin to schedule an exam term and course exam first.</span>
          </div>
        ) : rows.length === 0 ? (
          <div className="p-8 text-center text-xs text-slate-500">No eligible students found for this exam.</div>
        ) : (
          <table className="w-full text-left text-xs text-slate-600">
            <thead className="bg-slate-50 text-[11px] font-semibold text-slate-500 uppercase tracking-wider border-b border-slate-100">
              <tr>
                <th className="px-4 py-3.5">Student</th>
                <th className="px-4 py-3.5">Absent (AB)</th>
                <th className="px-4 py-3.5">Marks (/{selectedCourseExam.maxMarks})</th>
                <th className="px-4 py-3.5">Moderated</th>
                <th className="px-4 py-3.5">Grade</th>
                <th className="px-4 py-3.5">Remarks</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {rows.map((r) => (
                <tr key={r.studentId} className="hover:bg-slate-50/70">
                  <td className="px-4 py-3">
                    <div className="font-bold text-slate-900">{r.name}</div>
                    <div className="text-[11px] font-mono text-slate-500">
                      {r.enrolmentNo} · Roll {r.rollNumber}
                    </div>
                  </td>
                  <td className="px-4 py-3">
                    <input
                      type="checkbox"
                      disabled={isLocked}
                      checked={r.isAbsent}
                      onChange={(e) => updateRow(r.studentId, { isAbsent: e.target.checked })}
                      className="rounded border-slate-300 text-rose-600"
                    />
                  </td>
                  <td className="px-4 py-3">
                    <input
                      type="number"
                      min={0}
                      max={selectedCourseExam.maxMarks}
                      step="0.5"
                      disabled={isLocked || r.isAbsent}
                      value={r.isAbsent ? 0 : r.marksObtained}
                      onChange={(e) => updateRow(r.studentId, { marksObtained: Number(e.target.value) })}
                      className="w-24 px-2.5 py-1.5 bg-slate-50 border border-slate-200 rounded-lg text-xs font-mono font-bold text-slate-900 disabled:opacity-50"
                    />
                  </td>
                  <td className="px-4 py-3">
                    <input
                      type="number"
                      min={0}
                      max={selectedCourseExam.maxMarks}
                      step="0.5"
                      disabled={isLocked}
                      placeholder="Optional"
                      value={r.moderatedMarks}
                      onChange={(e) => updateRow(r.studentId, { moderatedMarks: e.target.value })}
                      className="w-24 px-2.5 py-1.5 bg-slate-50 border border-slate-200 rounded-lg text-xs font-mono disabled:opacity-50"
                    />
                  </td>
                  <td className="px-4 py-3">
                    <span
                      className={`px-2 py-0.5 rounded-full text-[11px] font-bold border ${
                        r.gradeLetter === 'F' || r.gradeLetter === 'AB' || r.gradeLetter === 'NP'
                          ? 'bg-rose-50 text-rose-700 border-rose-200'
                          : 'bg-emerald-50 text-emerald-700 border-emerald-200'
                      }`}
                    >
                      {r.gradeLetter} ({r.gradePoint})
                    </span>
                  </td>
                  <td className="px-4 py-3">
                    <input
                      type="text"
                      disabled={isLocked}
                      placeholder="Notes..."
                      value={r.remarks}
                      onChange={(e) => updateRow(r.studentId, { remarks: e.target.value })}
                      className="w-40 px-2.5 py-1.5 bg-slate-50 border border-slate-200 rounded-lg text-xs disabled:opacity-50"
                    />
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </div>
  );
}
