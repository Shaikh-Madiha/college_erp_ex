'use client';

import React, { useState, useEffect } from 'react';
import {
  FileCheck2,
  PlusCircle,
  Eye,
  CheckCircle2,
  Clock,
  Send,
  Award,
  X,
  AlertCircle,
  Calendar,
  Layers
} from 'lucide-react';
import apiClient from '@/lib/api';
import { getStoredUser } from '@/lib/auth';
import DataTable, { Column } from '@/components/shared/DataTable';
import { Assignment, AssignmentSubmission } from '@/lib/types';

export default function FacultyAssignmentsPage() {
  const [assignments, setAssignments] = useState<Assignment[]>([]);
  const [loading, setLoading] = useState(true);

  // Modals
  const [createModalOpen, setCreateModalOpen] = useState(false);
  const [submissionsModalOpen, setSubmissionsModalOpen] = useState(false);
  const [gradeModalOpen, setGradeModalOpen] = useState(false);

  // Selected state
  const [selectedAssignment, setSelectedAssignment] = useState<Assignment | null>(null);
  const [submissions, setSubmissions] = useState<AssignmentSubmission[]>([]);
  const [selectedSubmission, setSelectedSubmission] = useState<AssignmentSubmission | null>(null);

  // Create form
  const [form, setForm] = useState({
    courseId: 9, // CS101
    sectionId: 1, // Section A
    title: '',
    description: '',
    dueDate: new Date(Date.now() + 7 * 86400000).toISOString().slice(0, 16),
    maxMarks: 100,
  });

  // Grade form
  const [gradeForm, setGradeForm] = useState({
    marksObtained: 95,
    feedback: 'Excellent work and clean code structure.',
  });

  const [submitting, setSubmitting] = useState(false);
  const [msg, setMsg] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  const fetchAssignments = async () => {
    setLoading(true);
    try {
      const user = getStoredUser();
      const facultyId = user?.facultyId;
      if (!facultyId) {
        setAssignments([]);
        return;
      }
      const res = await apiClient.get(`/api/v1/assignments/faculty/${facultyId}`);
      if (res.data?.data && Array.isArray(res.data.data)) {
        setAssignments(res.data.data);
      }
    } catch {
      setAssignments([]);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchAssignments();
  }, []);

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    setMsg(null);

    try {
      const user = getStoredUser();
      const facultyId = user?.facultyId;
      if (!facultyId) {
        setMsg({ type: 'error', text: 'Faculty profile is not linked to this account.' });
        return;
      }
      await apiClient.post('/api/v1/assignments', {
        courseId: form.courseId,
        sectionId: form.sectionId,
        facultyId: facultyId,
        title: form.title.trim(),
        description: form.description.trim(),
        dueDate: new Date(form.dueDate).toISOString(),
        maxMarks: Number(form.maxMarks),
      });

      setMsg({ type: 'success', text: 'Assignment drafted successfully!' });
      setTimeout(() => {
        setCreateModalOpen(false);
        fetchAssignments();
        setForm({ courseId: 9, sectionId: 1, title: '', description: '', dueDate: new Date(Date.now() + 7 * 86400000).toISOString().slice(0, 16), maxMarks: 100 });
      }, 800);
    } catch (err: any) {
      setMsg({ type: 'error', text: err.response?.data?.message || err.message || 'Failed to create assignment' });
    } finally {
      setSubmitting(false);
    }
  };

  const handlePublish = async (assignment: Assignment) => {
    try {
      await apiClient.put(`/api/v1/assignments/${assignment.publicId}/publish`);
      fetchAssignments();
    } catch (err) {
      console.error(err);
    }
  };

  const handleViewSubmissions = async (assignment: Assignment) => {
    setSelectedAssignment(assignment);
    setSubmissionsModalOpen(true);
    try {
      const res = await apiClient.get(`/api/v1/assignments/${assignment.publicId}/submissions`);
      if (res.data?.data && Array.isArray(res.data.data)) {
        setSubmissions(res.data.data);
      }
    } catch {
      setSubmissions([]);
    }
  };

  const handleOpenGrade = (sub: AssignmentSubmission) => {
    setSelectedSubmission(sub);
    setGradeForm({
      marksObtained: sub.marksObtained != null ? sub.marksObtained : 90,
      feedback: sub.feedback || 'Well structured and tested.',
    });
    setGradeModalOpen(true);
  };

  const handleGradeSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedSubmission) return;
    setSubmitting(true);

    try {
      await apiClient.put(`/api/v1/assignments/submissions/${selectedSubmission.publicId}/grade`, {
        marksObtained: Number(gradeForm.marksObtained),
        feedback: gradeForm.feedback.trim(),
      });

      setGradeModalOpen(false);
      if (selectedAssignment) {
        handleViewSubmissions(selectedAssignment);
      }
      fetchAssignments();
    } catch (err: any) {
      alert('Failed to evaluate submission: ' + (err.response?.data?.message || err.message));
    } finally {
      setSubmitting(false);
    }
  };

  const columns: Column<Assignment>[] = [
    {
      header: 'Assignment Title',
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
            {row.courseCode || 'CS101'} · {row.courseName || 'Data Structures'}
          </span>
          <div className="text-[11px] text-slate-500">{row.sectionName || 'Section A'}</div>
        </div>
      ),
    },
    {
      header: 'Deadline & Marks',
      accessor: (row) => (
        <div>
          <div className="text-xs font-mono font-bold text-slate-800">Max Marks: {row.maxMarks}</div>
          <div className="text-[11px] text-slate-500">
            Due: {new Date(row.dueDate).toLocaleDateString()}
          </div>
        </div>
      ),
    },
    {
      header: 'Lifecycle Status',
      accessor: (row) => {
        const isPub = row.status === 'PUBLISHED';
        return (
          <span
            className={`inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-[10px] font-bold border ${
              isPub
                ? 'bg-emerald-50 text-emerald-700 border-emerald-200'
                : 'bg-amber-50 text-amber-700 border-amber-200'
            }`}
          >
            <span className={`w-1.5 h-1.5 rounded-full ${isPub ? 'bg-emerald-500' : 'bg-amber-500'}`}></span>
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
          <div className="text-xs font-semibold text-amber-600 uppercase tracking-wider">
            Assessment Engine
          </div>
          <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight mt-0.5">
            Course Assignment Management
          </h1>
          <p className="text-xs text-slate-500 mt-1">
            Author assignments, publish to student cohorts, inspect submitted code/files, and evaluate grades with feedback.
          </p>
        </div>

        <button
          onClick={() => {
            setCreateModalOpen(true);
            setMsg(null);
          }}
          className="px-4 py-2 bg-amber-600 hover:bg-amber-700 text-white rounded-xl text-xs font-bold shadow-sm shadow-amber-600/20 flex items-center gap-1.5 transition-all"
        >
          <PlusCircle className="w-4 h-4" />
          <span>Create Assignment</span>
        </button>
      </div>

      <DataTable
        columns={columns}
        data={assignments}
        loading={loading}
        searchPlaceholder="Filter assignments by title or course..."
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
              onClick={() => handleViewSubmissions(row)}
              className="px-2.5 py-1 bg-sky-50 hover:bg-sky-100 text-sky-800 border border-sky-200 rounded-lg text-xs font-semibold flex items-center gap-1 transition-colors"
            >
              <Eye className="w-3 h-3" />
              <span>Review Submissions ({row.submissionsCount ?? 0})</span>
            </button>
          </div>
        )}
      />

      {/* Submissions Review Modal */}
      {submissionsModalOpen && selectedAssignment && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/60 backdrop-blur-xs">
          <div className="w-full max-w-3xl bg-white rounded-2xl shadow-2xl border border-slate-200 overflow-hidden animate-in fade-in zoom-in-95 flex flex-col max-h-[85vh]">
            <div className="p-5 border-b border-slate-100 flex items-center justify-between bg-slate-50">
              <div>
                <h3 className="text-sm font-bold text-slate-900">
                  Submissions: {selectedAssignment.title}
                </h3>
                <p className="text-[11px] text-slate-500">
                  Max Marks: {selectedAssignment.maxMarks} · Due: {new Date(selectedAssignment.dueDate).toLocaleString()}
                </p>
              </div>
              <button onClick={() => setSubmissionsModalOpen(false)} className="text-slate-400 hover:text-slate-600">
                <X className="w-4 h-4" />
              </button>
            </div>

            <div className="p-5 overflow-y-auto space-y-3 flex-1">
              {submissions.length === 0 ? (
                <p className="text-center text-xs text-slate-400 py-8">No student submissions received yet.</p>
              ) : (
                submissions.map((sub) => {
                  const isGraded = sub.status === 'GRADED';
                  return (
                    <div
                      key={sub.id}
                      className="p-4 rounded-xl border border-slate-200 bg-slate-50/50 hover:bg-white transition-all space-y-2.5"
                    >
                      <div className="flex items-center justify-between">
                        <div>
                          <div className="font-bold text-slate-900 text-xs">{sub.studentName}</div>
                          <div className="text-[11px] font-mono text-slate-500">{sub.studentEnrolmentNo}</div>
                        </div>

                        <div className="flex items-center gap-2">
                          <span
                            className={`px-2 py-0.5 rounded-full text-[10px] font-bold border ${
                              isGraded
                                ? 'bg-emerald-50 text-emerald-700 border-emerald-200'
                                : 'bg-amber-50 text-amber-700 border-amber-200'
                            }`}
                          >
                            {sub.status}
                          </span>
                          <button
                            onClick={() => handleOpenGrade(sub)}
                            className="px-3 py-1 bg-amber-600 hover:bg-amber-700 text-white rounded-lg text-xs font-semibold flex items-center gap-1 shadow-xs"
                          >
                            <Award className="w-3.5 h-3.5" />
                            <span>{isGraded ? 'Update Grade' : 'Grade Submission'}</span>
                          </button>
                        </div>
                      </div>

                      <div className="p-2.5 rounded-lg bg-white border border-slate-200 text-xs text-slate-700 font-mono text-[11px]">
                        {sub.submissionText || 'No text submitted.'}
                      </div>

                      {isGraded && (
                        <div className="flex items-center justify-between text-xs pt-1 border-t border-slate-100 text-slate-600">
                          <div>
                            <span className="font-semibold text-slate-800">Marks Awarded: </span>
                            <span className="font-bold text-emerald-700">{sub.marksObtained} / {selectedAssignment.maxMarks}</span>
                          </div>
                          <div className="italic text-slate-500 text-[11px]">
                            &ldquo;{sub.feedback}&rdquo;
                          </div>
                        </div>
                      )}
                    </div>
                  );
                })
              )}
            </div>
          </div>
        </div>
      )}

      {/* Grade Dialog */}
      {gradeModalOpen && selectedSubmission && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/60 backdrop-blur-xs">
          <div className="w-full max-w-md bg-white rounded-2xl shadow-2xl border border-slate-200 overflow-hidden animate-in fade-in zoom-in-95">
            <div className="p-4 border-b border-slate-100 flex items-center justify-between bg-slate-50">
              <h3 className="text-sm font-bold text-slate-900">
                Grade: {selectedSubmission.studentName}
              </h3>
              <button onClick={() => setGradeModalOpen(false)} className="text-slate-400 hover:text-slate-600">
                <X className="w-4 h-4" />
              </button>
            </div>

            <form onSubmit={handleGradeSubmit} className="p-5 space-y-3.5">
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">
                  Marks Awarded (Out of {selectedAssignment?.maxMarks || 100})
                </label>
                <input
                  type="number"
                  step="0.5"
                  required
                  min="0"
                  max={selectedAssignment?.maxMarks || 100}
                  value={gradeForm.marksObtained}
                  onChange={(e) => setGradeForm({ ...gradeForm, marksObtained: Number(e.target.value) })}
                  className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800 font-mono font-bold"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">
                  Faculty Evaluation Feedback
                </label>
                <textarea
                  rows={3}
                  required
                  value={gradeForm.feedback}
                  onChange={(e) => setGradeForm({ ...gradeForm, feedback: e.target.value })}
                  placeholder="Provide constructive feedback on algorithm correctness and edge cases..."
                  className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                />
              </div>

              <div className="pt-2 flex justify-end gap-2 border-t border-slate-100">
                <button type="button" onClick={() => setGradeModalOpen(false)} className="px-4 py-2 rounded-xl text-xs font-semibold text-slate-600 hover:bg-slate-100">
                  Cancel
                </button>
                <button type="submit" disabled={submitting} className="px-4 py-2 bg-amber-600 hover:bg-amber-700 text-white rounded-xl text-xs font-bold">
                  {submitting ? 'Saving...' : 'Confirm Evaluation'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Create Modal */}
      {createModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/60 backdrop-blur-xs">
          <div className="w-full max-w-md bg-white rounded-2xl shadow-2xl border border-slate-200 overflow-hidden animate-in fade-in zoom-in-95">
            <div className="p-4 border-b border-slate-100 flex items-center justify-between bg-slate-50">
              <h3 className="text-sm font-bold text-slate-900">Create New Course Assignment</h3>
              <button onClick={() => setCreateModalOpen(false)} className="text-slate-400 hover:text-slate-600">
                <X className="w-4 h-4" />
              </button>
            </div>

            <form onSubmit={handleCreate} className="p-5 space-y-3.5">
              {msg && (
                <div className={`p-2.5 rounded-xl text-xs flex items-center gap-2 ${msg.type === 'success' ? 'bg-emerald-50 text-emerald-800' : 'bg-rose-50 text-rose-800'}`}>
                  {msg.type === 'success' ? <CheckCircle2 className="w-4 h-4" /> : <AlertCircle className="w-4 h-4" />}
                  <span>{msg.text}</span>
                </div>
              )}

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Assignment Title</label>
                <input
                  type="text"
                  required
                  placeholder="e.g. Assignment 2: Graph Dijkstra & Shortest Path"
                  value={form.title}
                  onChange={(e) => setForm({ ...form, title: e.target.value })}
                  className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Problem Statement & Description</label>
                <textarea
                  rows={3}
                  required
                  placeholder="Define task deliverables, complexity limits, and test case requirements..."
                  value={form.description}
                  onChange={(e) => setForm({ ...form, description: e.target.value })}
                  className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                />
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Due Date</label>
                  <input
                    type="datetime-local"
                    required
                    value={form.dueDate}
                    onChange={(e) => setForm({ ...form, dueDate: e.target.value })}
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Max Marks</label>
                  <input
                    type="number"
                    required
                    value={form.maxMarks}
                    onChange={(e) => setForm({ ...form, maxMarks: Number(e.target.value) })}
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                  />
                </div>
              </div>

              <div className="pt-2 flex justify-end gap-2 border-t border-slate-100">
                <button type="button" onClick={() => setCreateModalOpen(false)} className="px-4 py-2 rounded-xl text-xs font-semibold text-slate-600 hover:bg-slate-100">
                  Cancel
                </button>
                <button type="submit" disabled={submitting} className="px-4 py-2 bg-amber-600 hover:bg-amber-700 text-white rounded-xl text-xs font-bold">
                  {submitting ? 'Creating...' : 'Draft Assignment'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
