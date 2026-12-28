'use client';

import React, { useState, useEffect, useCallback } from 'react';
import {
  PlusCircle,
  Eye,
  CheckCircle2,
  Clock,
  Send,
  X,
  AlertCircle,
  Check,
  Trash2,
  Plus,
  FileText,
} from 'lucide-react';
import apiClient from '@/lib/api';
import { getStoredUser } from '@/lib/auth';
import DataTable, { Column } from '@/components/shared/DataTable';
import { OnlineExam, StudentExamAttempt } from '@/lib/types';

interface McqOption {
  optionText: string;
  isCorrect: boolean;
  orderSeq: number;
}

interface McqQuestion {
  questionText: string;
  questionType: 'MCQ';
  marks: number;
  orderSeq: number;
  options: McqOption[];
}

interface CourseOption {
  id: number;
  code: string;
  name: string;
}

interface SectionOption {
  id: number;
  name: string;
  semesterNumber?: number;
}

interface FacultyOption {
  id: number;
  employeeId?: string;
  firstName: string;
  lastName?: string;
}

function makeEmptyQuestion(seq: number): McqQuestion {
  return {
    questionText: '',
    questionType: 'MCQ',
    marks: 5,
    orderSeq: seq,
    options: [
      { optionText: '', isCorrect: true, orderSeq: 1 },
      { optionText: '', isCorrect: false, orderSeq: 2 },
      { optionText: '', isCorrect: false, orderSeq: 3 },
      { optionText: '', isCorrect: false, orderSeq: 4 },
    ],
  };
}

export default function FacultyOnlineExamsPage() {
  const [exams, setExams] = useState<OnlineExam[]>([]);
  const [courses, setCourses] = useState<CourseOption[]>([]);
  const [sections, setSections] = useState<SectionOption[]>([]);
  const [facultyList, setFacultyList] = useState<FacultyOption[]>([]);
  const [selectedFacultyId, setSelectedFacultyId] = useState<number | ''>('');
  const [loading, setLoading] = useState(true);

  const [createModalOpen, setCreateModalOpen] = useState(false);
  const [attemptsModalOpen, setAttemptsModalOpen] = useState(false);
  const [selectedExam, setSelectedExam] = useState<OnlineExam | null>(null);
  const [attempts, setAttempts] = useState<StudentExamAttempt[]>([]);

  const [form, setForm] = useState({
    courseId: '' as number | '',
    sectionId: '' as number | '',
    title: '',
    description: '',
    durationMinutes: 30,
    passMarks: 10,
    startTime: new Date().toISOString().slice(0, 16),
    endTime: new Date(Date.now() + 7 * 86400000).toISOString().slice(0, 16),
  });

  const [questions, setQuestions] = useState<McqQuestion[]>([makeEmptyQuestion(1)]);

  const [showBulkParser, setShowBulkParser] = useState(false);
  const [bulkText, setBulkText] = useState('');

  const [submitting, setSubmitting] = useState(false);
  const [msg, setMsg] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  const totalMarks = questions.reduce((sum, q) => sum + Number(q.marks || 0), 0);

  const fetchExams = useCallback(async (facId?: number | '') => {
    const user = getStoredUser();
    const targetFacId = facId || user?.facultyId;
    if (!targetFacId) {
      setExams([]);
      setLoading(false);
      return;
    }
    setLoading(true);
    try {
      const res = await apiClient.get(`/api/v1/online-exams/faculty/${targetFacId}`);
      setExams(Array.isArray(res.data?.data) ? res.data.data : []);
    } catch {
      setExams([]);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    const user = getStoredUser();
    async function init() {
      const collegeParams = user?.collegeId ? { collegeId: user.collegeId } : {};
      const [coursesRes, sectionsRes, facRes] = await Promise.all([
        apiClient.get('/api/v1/academic/subjects', { params: { size: 100, ...(user?.collegeId ? { collegeId: user.collegeId } : {}) } }).catch(() => null),
        apiClient.get('/api/v1/sections', { params: { size: 100, ...collegeParams } }).catch(() => null),
        !user?.facultyId
          ? apiClient.get('/api/v1/faculty', { params: { size: 100, ...collegeParams } }).catch(() => null)
          : Promise.resolve(null),
      ]);

      const cList: CourseOption[] = coursesRes?.data?.data?.content || coursesRes?.data?.data || [];
      const sList: SectionOption[] = sectionsRes?.data?.data?.content || sectionsRes?.data?.data || [];
      const fList: FacultyOption[] = facRes?.data?.data?.content || facRes?.data?.data || [];

      setCourses(cList);
      setSections(sList);
      setFacultyList(fList);

      const initialFacId = user?.facultyId || fList[0]?.id || '';
      setSelectedFacultyId(initialFacId);
      setForm((prev) => ({
        ...prev,
        courseId: prev.courseId || cList[0]?.id || '',
        sectionId: prev.sectionId || sList[0]?.id || '',
      }));

      await fetchExams(initialFacId);
    }
    void init();
  }, [fetchExams]);

  const updateQuestion = (qIdx: number, patch: Partial<McqQuestion>) => {
    setQuestions((prev) => prev.map((q, i) => (i === qIdx ? { ...q, ...patch } : q)));
  };

  const updateOptionText = (qIdx: number, oIdx: number, text: string) => {
    setQuestions((prev) =>
      prev.map((q, i) =>
        i === qIdx
          ? {
              ...q,
              options: q.options.map((o, j) => (j === oIdx ? { ...o, optionText: text } : o)),
            }
          : q
      )
    );
  };

  const setCorrectOption = (qIdx: number, oIdx: number) => {
    setQuestions((prev) =>
      prev.map((q, i) =>
        i === qIdx
          ? {
              ...q,
              options: q.options.map((o, j) => ({ ...o, isCorrect: j === oIdx })),
            }
          : q
      )
    );
  };

  const addQuestion = () => {
    setQuestions((prev) => [...prev, makeEmptyQuestion(prev.length + 1)]);
  };

  const removeQuestion = (qIdx: number) => {
    setQuestions((prev) =>
      prev
        .filter((_, i) => i !== qIdx)
        .map((q, idx) => ({ ...q, orderSeq: idx + 1 }))
    );
  };

  const handleParseBulkMcqs = () => {
    const blocks = bulkText
      .split(/\n\s*\n+/)
      .map((b) => b.trim())
      .filter(Boolean);
    const parsed: McqQuestion[] = [];
    for (const block of blocks) {
      const lines = block.split('\n').map((l) => l.trim()).filter(Boolean);
      const qLine = lines.find((l) => /^Q\d*[:.)]/i.test(l)) || lines[0];
      const optLines = lines.filter((l) => /^[A-D][.):]/i.test(l)).slice(0, 4);
      const ansLine = lines.find((l) => /^Answer\s*[:=]/i.test(l));
      if (!qLine || optLines.length < 4) continue;
      const ansLetter = (ansLine?.match(/[A-D]/i)?.[0] || 'A').toUpperCase();
      const ansIdx = Math.max(0, ['A', 'B', 'C', 'D'].indexOf(ansLetter));
      parsed.push({
        questionText: qLine.replace(/^Q\d*[:.)]\s*/i, '').trim(),
        questionType: 'MCQ',
        marks: 5,
        orderSeq: parsed.length + 1,
        options: optLines.map((ol, i) => ({
          optionText: ol.replace(/^[A-D][.):]\s*/i, '').trim(),
          isCorrect: i === ansIdx,
          orderSeq: i + 1,
        })),
      });
    }
    if (parsed.length === 0) {
      setMsg({ type: 'error', text: 'Could not parse any 4-option MCQs. Use Q:, A), B), C), D), Answer: B format.' });
      return;
    }
    setQuestions((prev) => {
      const cleaned = prev.length === 1 && !prev[0].questionText.trim() ? [] : prev;
      return [...cleaned, ...parsed].map((q, i) => ({ ...q, orderSeq: i + 1 }));
    });
    setMsg({ type: 'success', text: `Imported ${parsed.length} MCQ question(s) from text.` });
    setShowBulkParser(false);
  };

  const handleCreateExam = async (e: React.FormEvent) => {
    e.preventDefault();
    setMsg(null);
    const user = getStoredUser();
    const effectiveFacultyId = user?.facultyId || (selectedFacultyId ? Number(selectedFacultyId) : undefined);

    if (!effectiveFacultyId) {
      setMsg({ type: 'error', text: 'Please select a faculty member.' });
      return;
    }
    if (!form.courseId || !form.sectionId) {
      setMsg({ type: 'error', text: 'Please select both a course and a section.' });
      return;
    }
    if (questions.length === 0) {
      setMsg({ type: 'error', text: 'Add at least one MCQ question.' });
      return;
    }
    for (let i = 0; i < questions.length; i++) {
      const q = questions[i];
      if (!q.questionText.trim()) {
        setMsg({ type: 'error', text: `Question ${i + 1} text cannot be empty.` });
        return;
      }
      if (q.options.some((o) => !o.optionText.trim())) {
        setMsg({ type: 'error', text: `All 4 options in Question ${i + 1} must be filled.` });
        return;
      }
      if (!q.options.some((o) => o.isCorrect)) {
        setMsg({ type: 'error', text: `Select a correct answer for Question ${i + 1}.` });
        return;
      }
    }

    setSubmitting(true);
    try {
      await apiClient.post('/api/v1/online-exams', {
        courseId: Number(form.courseId),
        sectionId: Number(form.sectionId),
        facultyId: effectiveFacultyId,
        title: form.title.trim(),
        description: form.description.trim(),
        durationMinutes: Number(form.durationMinutes),
        totalMarks,
        passMarks: Number(form.passMarks),
        startTime: new Date(form.startTime).toISOString(),
        endTime: new Date(form.endTime).toISOString(),
        questions: questions.map((q, idx) => ({
          ...q,
          orderSeq: idx + 1,
          marks: Number(q.marks || 1),
          options: q.options.map((o, oIdx) => ({ ...o, orderSeq: oIdx + 1 })),
        })),
      });

      setMsg({ type: 'success', text: `Online exam saved with ${questions.length} MCQ question(s)!` });
      setTimeout(() => {
        setCreateModalOpen(false);
        void fetchExams(effectiveFacultyId);
      }, 700);
    } catch (err: any) {
      setMsg({ type: 'error', text: err.response?.data?.message || err.message || 'Failed to create exam' });
    } finally {
      setSubmitting(false);
    }
  };

  const handlePublish = async (exam: OnlineExam) => {
    try {
      await apiClient.put(`/api/v1/online-exams/${exam.publicId}/publish`);
      void fetchExams(selectedFacultyId);
    } catch (err) {
      console.error(err);
    }
  };

  const handleViewAttempts = async (exam: OnlineExam) => {
    setSelectedExam(exam);
    setAttemptsModalOpen(true);
    try {
      const res = await apiClient.get(`/api/v1/online-exams/${exam.publicId}/attempts`);
      setAttempts(Array.isArray(res.data?.data) ? res.data.data : []);
    } catch {
      setAttempts([]);
    }
  };

  const columns: Column<OnlineExam>[] = [
    {
      header: 'Exam Assessment Title',
      accessor: (row) => (
        <div>
          <div className="font-bold text-slate-900">{row.title}</div>
          <div className="text-[11px] text-slate-500 line-clamp-1">{row.description}</div>
        </div>
      ),
    },
    {
      header: 'Course & Cohort',
      accessor: (row) => (
        <div>
          <span className="font-semibold text-slate-800 text-xs">
            {row.courseCode} · {row.courseName}
          </span>
          <div className="text-[11px] text-slate-500">{row.sectionName || 'All'}</div>
        </div>
      ),
    },
    {
      header: 'Duration & Pass Score',
      accessor: (row) => (
        <div>
          <div className="text-xs font-mono font-bold text-slate-800 flex items-center gap-1">
            <Clock className="w-3.5 h-3.5 text-indigo-500" />
            <span>{row.durationMinutes} Minutes</span>
          </div>
          <div className="text-[11px] text-slate-500">
            Pass Marks: <span className="font-bold text-emerald-600">{row.passMarks}</span> / {row.totalMarks}
          </div>
        </div>
      ),
    },
    {
      header: 'Status',
      accessor: (row) => {
        const isActive = row.status === 'ACTIVE' || row.status === 'PUBLISHED';
        return (
          <span
            className={`inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-[10px] font-bold border ${
              isActive
                ? 'bg-emerald-50 text-emerald-700 border-emerald-200'
                : 'bg-amber-50 text-amber-700 border-amber-200'
            }`}
          >
            <span className={`w-1.5 h-1.5 rounded-full ${isActive ? 'bg-emerald-500' : 'bg-amber-500'}`}></span>
            {row.status}
          </span>
        );
      },
    },
  ];

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
        <div>
          <div className="text-xs font-semibold text-purple-600 uppercase tracking-wider">
            Online Examination Studio
          </div>
          <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight mt-0.5">
            Timed MCQ Exams &amp; Question Generator
          </h1>
          <p className="text-xs text-slate-500 mt-1">
            Create multi-question MCQs with 4 options, mark right &amp; wrong answers, or generate questions from built-in topic banks.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          {facultyList.length > 0 && (
            <select
              value={selectedFacultyId}
              onChange={(e) => {
                const id = e.target.value ? Number(e.target.value) : '';
                setSelectedFacultyId(id);
                void fetchExams(id);
              }}
              className="px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs font-semibold text-slate-700"
            >
              {facultyList.map((f) => (
                <option key={f.id} value={f.id}>
                  {f.firstName} {f.lastName || ''} {f.employeeId ? `(${f.employeeId})` : ''}
                </option>
              ))}
            </select>
          )}
          <button
            onClick={() => {
              setCreateModalOpen(true);
              setMsg(null);
            }}
            className="px-4 py-2 bg-purple-600 hover:bg-purple-700 text-white rounded-xl text-xs font-bold shadow-sm shadow-purple-600/20 flex items-center gap-1.5 transition-all"
          >
            <PlusCircle className="w-4 h-4" />
            <span>Author MCQ Exam</span>
          </button>
        </div>
      </div>

      <DataTable
        columns={columns}
        data={exams}
        loading={loading}
        searchPlaceholder="Filter exams by title or course..."
        actions={(row) => (
          <div className="flex items-center justify-end gap-2">
            {row.status === 'DRAFT' && (
              <button
                onClick={() => handlePublish(row)}
                className="px-2.5 py-1 bg-emerald-50 hover:bg-emerald-100 text-emerald-800 border border-emerald-200 rounded-lg text-xs font-semibold flex items-center gap-1 transition-colors"
              >
                <Send className="w-3 h-3" />
                <span>Publish</span>
              </button>
            )}
            <button
              onClick={() => handleViewAttempts(row)}
              className="px-2.5 py-1 bg-purple-50 hover:bg-purple-100 text-purple-800 border border-purple-200 rounded-lg text-xs font-semibold flex items-center gap-1 transition-colors"
            >
              <Eye className="w-3 h-3" />
              <span>Review Attempts</span>
            </button>
          </div>
        )}
      />

      {/* Attempts Review Modal */}
      {attemptsModalOpen && selectedExam && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/60 backdrop-blur-xs">
          <div className="w-full max-w-2xl bg-white rounded-2xl shadow-2xl border border-slate-200 overflow-hidden flex flex-col max-h-[85vh]">
            <div className="p-5 border-b border-slate-100 flex items-center justify-between bg-slate-50">
              <div>
                <h3 className="text-sm font-bold text-slate-900">Student Attempts: {selectedExam.title}</h3>
                <p className="text-[11px] text-slate-500">
                  Duration: {selectedExam.durationMinutes} mins · Total Marks: {selectedExam.totalMarks} · Pass: {selectedExam.passMarks}
                </p>
              </div>
              <button onClick={() => setAttemptsModalOpen(false)} className="text-slate-400 hover:text-slate-600">
                <X className="w-4 h-4" />
              </button>
            </div>
            <div className="p-5 overflow-y-auto space-y-3 flex-1">
              {attempts.length === 0 ? (
                <p className="text-center text-xs text-slate-400 py-8">No student exam attempts recorded yet.</p>
              ) : (
                attempts.map((att) => {
                  const passed = (att.score || 0) >= (selectedExam.passMarks || 0);
                  return (
                    <div key={att.id} className="p-3.5 rounded-xl border border-slate-200 bg-slate-50/50 flex items-center justify-between text-xs">
                      <div>
                        <div className="font-bold text-slate-900">{att.studentName || 'Student'}</div>
                        <div className="text-[11px] font-mono text-slate-500">
                          {att.studentEnrolmentNo || '—'} · Submitted: {att.submittedAt ? new Date(att.submittedAt).toLocaleString() : 'In Progress'}
                        </div>
                      </div>
                      <div className="flex items-center gap-3">
                        <div className="text-right">
                          <div className="font-bold text-slate-900 text-sm">
                            {att.score != null ? `${att.score} / ${selectedExam.totalMarks}` : 'In Test'}
                          </div>
                          <span className={`text-[10px] font-bold px-1.5 py-0.5 rounded ${passed ? 'bg-emerald-100 text-emerald-800' : 'bg-rose-100 text-rose-800'}`}>
                            {passed ? 'QUALIFIED' : 'FAILED'}
                          </span>
                        </div>
                      </div>
                    </div>
                  );
                })
              )}
            </div>
          </div>
        </div>
      )}

      {/* Create MCQ Exam Modal */}
      {createModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/60 backdrop-blur-xs">
          <div className="w-full max-w-4xl bg-white rounded-2xl shadow-2xl border border-slate-200 overflow-hidden flex flex-col max-h-[92vh]">
            <div className="p-4 border-b border-slate-100 flex items-center justify-between bg-slate-50">
              <div>
                <h3 className="text-sm font-bold text-slate-900">MCQ Online Exam Builder &amp; Generator</h3>
                <p className="text-[11px] text-slate-500">
                  {questions.length} question(s) · Auto-calculated Total Marks: <strong className="font-mono text-purple-700">{totalMarks}</strong>
                </p>
              </div>
              <button onClick={() => setCreateModalOpen(false)} className="text-slate-400 hover:text-slate-600">
                <X className="w-4 h-4" />
              </button>
            </div>

            <form onSubmit={handleCreateExam} className="p-5 overflow-y-auto space-y-4 flex-1">
              {msg && (
                <div className={`p-2.5 rounded-xl text-xs flex items-center gap-2 border ${msg.type === 'success' ? 'bg-emerald-50 text-emerald-800 border-emerald-200' : 'bg-rose-50 text-rose-800 border-rose-200'}`}>
                  {msg.type === 'success' ? <CheckCircle2 className="w-4 h-4 shrink-0" /> : <AlertCircle className="w-4 h-4 shrink-0" />}
                  <span>{msg.text}</span>
                </div>
              )}

              {/* Exam Metadata */}
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Course / Subject</label>
                  <select
                    required
                    value={form.courseId}
                    onChange={(e) => setForm({ ...form, courseId: e.target.value ? Number(e.target.value) : '' })}
                    className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs text-slate-800"
                  >
                    <option value="">Select course...</option>
                    {courses.map((c) => (
                      <option key={c.id} value={c.id}>{c.code} — {c.name}</option>
                    ))}
                  </select>
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Section / Cohort</label>
                  <select
                    required
                    value={form.sectionId}
                    onChange={(e) => setForm({ ...form, sectionId: e.target.value ? Number(e.target.value) : '' })}
                    className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs text-slate-800"
                  >
                    <option value="">Select section...</option>
                    {sections.map((s) => (
                      <option key={s.id} value={s.id}>{s.name}{s.semesterNumber ? ` (Sem ${s.semesterNumber})` : ''}</option>
                    ))}
                  </select>
                </div>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Exam Title</label>
                  <input
                    type="text"
                    required
                    placeholder="e.g. Unit 1 Quiz: Data Structures"
                    value={form.title}
                    onChange={(e) => setForm({ ...form, title: e.target.value })}
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs"
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Instructions</label>
                  <input
                    type="text"
                    required
                    placeholder="Select the single best option for each MCQ."
                    value={form.description}
                    onChange={(e) => setForm({ ...form, description: e.target.value })}
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs"
                  />
                </div>
              </div>

              <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Duration (Mins)</label>
                  <input type="number" min={5} required value={form.durationMinutes} onChange={(e) => setForm({ ...form, durationMinutes: Number(e.target.value) })} className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs font-mono" />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Total Marks (Auto)</label>
                  <input type="number" readOnly value={totalMarks} className="w-full px-3 py-2 bg-slate-100 border border-slate-200 rounded-xl text-xs font-mono font-bold text-purple-700" />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Pass Marks</label>
                  <input type="number" min={0} max={totalMarks} required value={form.passMarks} onChange={(e) => setForm({ ...form, passMarks: Number(e.target.value) })} className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs font-mono" />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">End Window</label>
                  <input type="datetime-local" required value={form.endTime} onChange={(e) => setForm({ ...form, endTime: e.target.value })} className="w-full px-2 py-2 bg-white border border-slate-200 rounded-xl text-[11px] font-mono" />
                </div>
              </div>

              <div className="p-3.5 rounded-2xl bg-slate-50 border border-slate-200 space-y-2.5">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="text-xs font-bold text-slate-900 flex items-center gap-1.5">
                    <FileText className="w-4 h-4 text-blue-700" />
                    <span>Create exam questions</span>
                  </div>
                  <button
                    type="button"
                    onClick={() => setShowBulkParser((v) => !v)}
                    className="text-[11px] font-bold text-indigo-700 hover:text-indigo-900 inline-flex items-center gap-1"
                  >
                    <FileText className="w-3.5 h-3.5" />
                    <span>{showBulkParser ? 'Hide Bulk Parser' : 'Paste & Import MCQs'}</span>
                  </button>
                </div>

                <div className="flex flex-wrap items-center gap-2">
                  <button
                    type="button"
                    onClick={addQuestion}
                    className="px-3.5 py-1.5 bg-white hover:bg-slate-50 border border-slate-200 text-slate-800 rounded-xl text-xs font-bold flex items-center gap-1 ml-auto"
                  >
                    <Plus className="w-3.5 h-3.5" />
                    <span>Add Blank MCQ</span>
                  </button>
                </div>

                {showBulkParser && (
                  <div className="space-y-2 pt-2 border-t border-purple-200/70">
                    <textarea
                      rows={5}
                      value={bulkText}
                      onChange={(e) => setBulkText(e.target.value)}
                      className="w-full p-2.5 bg-white border border-indigo-200 rounded-xl text-xs font-mono"
                      placeholder={'Q: Question text?\nA) Option 1\nB) Option 2\nC) Option 3\nD) Option 4\nAnswer: B'}
                    />
                    <div className="flex justify-end">
                      <button
                        type="button"
                        onClick={handleParseBulkMcqs}
                        className="px-3.5 py-1.5 bg-indigo-600 hover:bg-indigo-700 text-white rounded-xl text-xs font-bold"
                      >
                        Parse &amp; Add MCQs
                      </button>
                    </div>
                  </div>
                )}
              </div>

              {/* Editable MCQ List */}
              <div className="space-y-3">
                {questions.map((q, qIdx) => (
                  <div key={qIdx} className="p-4 rounded-2xl bg-slate-50 border border-slate-200 space-y-3">
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-xs font-extrabold text-slate-800">
                        Question {qIdx + 1} · 4 Options (Click badge to mark Right / Wrong)
                      </span>
                      <div className="flex items-center gap-2">
                        <label className="text-[11px] font-semibold text-slate-600 flex items-center gap-1">
                          Marks:
                          <input
                            type="number"
                            min={1}
                            value={q.marks}
                            onChange={(e) => updateQuestion(qIdx, { marks: Number(e.target.value) })}
                            className="w-14 px-2 py-1 bg-white border border-slate-200 rounded-lg text-xs font-mono font-bold"
                          />
                        </label>
                        {questions.length > 1 && (
                          <button
                            type="button"
                            onClick={() => removeQuestion(qIdx)}
                            className="p-1.5 text-rose-600 hover:bg-rose-50 rounded-lg"
                            title="Delete question"
                          >
                            <Trash2 className="w-3.5 h-3.5" />
                          </button>
                        )}
                      </div>
                    </div>

                    <input
                      type="text"
                      required
                      placeholder={`Enter question ${qIdx + 1} text...`}
                      value={q.questionText}
                      onChange={(e) => updateQuestion(qIdx, { questionText: e.target.value })}
                      className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs font-medium text-slate-900"
                    />

                    <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                      {q.options.map((opt, oIdx) => {
                        const letter = ['A', 'B', 'C', 'D'][oIdx] || String(oIdx + 1);
                        return (
                          <div
                            key={oIdx}
                            className={`p-2 rounded-xl border flex items-center gap-2 transition-colors ${
                              opt.isCorrect
                                ? 'bg-emerald-50 border-emerald-300'
                                : 'bg-white border-slate-200'
                            }`}
                          >
                            <button
                              type="button"
                              onClick={() => setCorrectOption(qIdx, oIdx)}
                              className={`px-2 py-1 rounded-lg text-[10px] font-bold shrink-0 flex items-center gap-1 border ${
                                opt.isCorrect
                                  ? 'bg-emerald-600 text-white border-emerald-600'
                                  : 'bg-rose-50 text-rose-600 border-rose-200 hover:bg-emerald-50 hover:text-emerald-700 hover:border-emerald-300'
                              }`}
                              title="Click to mark as RIGHT answer"
                            >
                              {opt.isCorrect ? <Check className="w-3 h-3" /> : <X className="w-3 h-3" />}
                              <span>{letter} · {opt.isCorrect ? 'RIGHT' : 'WRONG'}</span>
                            </button>
                            <input
                              type="text"
                              required
                              placeholder={`Option ${letter}`}
                              value={opt.optionText}
                              onChange={(e) => updateOptionText(qIdx, oIdx, e.target.value)}
                              className="w-full bg-transparent text-xs text-slate-800 focus:outline-none"
                            />
                          </div>
                        );
                      })}
                    </div>
                  </div>
                ))}
              </div>

              <div className="pt-3 flex justify-end gap-2 border-t border-slate-100">
                <button type="button" onClick={() => setCreateModalOpen(false)} className="px-4 py-2 rounded-xl text-xs font-semibold text-slate-600 hover:bg-slate-100">
                  Cancel
                </button>
                <button type="submit" disabled={submitting} className="px-5 py-2 bg-purple-600 hover:bg-purple-700 disabled:opacity-50 text-white rounded-xl text-xs font-bold shadow-sm">
                  {submitting ? 'Saving Exam...' : `Save Exam (${questions.length} MCQs · ${totalMarks} Marks)`}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
