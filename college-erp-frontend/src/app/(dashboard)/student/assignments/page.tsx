'use client';

import React, { useState, useEffect } from 'react';
import {
  FileCheck2,
  UploadCloud,
  CheckCircle2,
  Clock,
  Send,
  Award,
  X,
  AlertCircle,
  FileText
} from 'lucide-react';
import apiClient from '@/lib/api';
import { getStoredUser } from '@/lib/auth';
import DataTable, { Column } from '@/components/shared/DataTable';
import { Assignment } from '@/lib/types';

export default function StudentAssignmentsPage() {
  const [assignments, setAssignments] = useState<Assignment[]>([]);
  const [loading, setLoading] = useState(true);
  const [submitModalOpen, setSubmitModalOpen] = useState(false);
  const [selectedAssignment, setSelectedAssignment] = useState<Assignment | null>(null);

  const [submissionText, setSubmissionText] = useState('');
  const [attachmentUrl, setAttachmentUrl] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [msg, setMsg] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  const fetchAssignments = async () => {
    setLoading(true);
    try {
      const user = getStoredUser();
      const studentId = user?.studentId;
      if (!studentId) {
        setAssignments([]);
        return;
      }
      const res = await apiClient.get(`/api/v1/assignments/student/${studentId}`);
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

  const handleOpenSubmit = (asgn: Assignment) => {
    setSelectedAssignment(asgn);
    setSubmissionText('');
    setAttachmentUrl('');
    setMsg(null);
    setSubmitModalOpen(true);
  };

  const handleSubmitSolution = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedAssignment) return;
    setSubmitting(true);
    setMsg(null);

    try {
      const user = getStoredUser();
      const studentId = user?.studentId;
      if (!studentId) {
        setMsg({ type: 'error', text: 'Student profile is not linked to this account.' });
        return;
      }
      await apiClient.post(`/api/v1/assignments/${selectedAssignment.publicId}/submissions`, {
        studentId: studentId,
        submissionText: submissionText.trim(),
        attachmentUrl: attachmentUrl.trim() || undefined,
      });

      setMsg({ type: 'success', text: 'Assignment solution submitted successfully to faculty!' });
      setTimeout(() => {
        setSubmitModalOpen(false);
        fetchAssignments();
      }, 1000);
    } catch (err: any) {
      setMsg({ type: 'error', text: err.response?.data?.message || err.message || 'Submission failed' });
    } finally {
      setSubmitting(false);
    }
  };

  const columns: Column<Assignment>[] = [
    {
      header: 'Task & Description',
      accessor: (row) => (
        <div>
          <div className="font-bold text-slate-900">{row.title}</div>
          <div className="text-[11px] text-slate-500 line-clamp-1">{row.description}</div>
        </div>
      ),
    },
    {
      header: 'Course',
      accessor: (row) => (
        <span className="font-semibold text-slate-800 text-xs">
          {row.courseCode || 'CS101'} · {row.courseName || 'Algorithms'}
        </span>
      ),
    },
    {
      header: 'Due Date',
      accessor: (row) => (
        <div className="flex items-center gap-1.5 text-xs font-mono text-slate-700">
          <Clock className="w-3.5 h-3.5 text-slate-400" />
          <span>{new Date(row.dueDate).toLocaleDateString()}</span>
        </div>
      ),
    },
    {
      header: 'Max Marks',
      accessor: (row) => (
        <span className="font-mono text-xs font-bold text-slate-800">{row.maxMarks}</span>
      ),
    },
    {
      header: 'Status',
      accessor: (row) => (
        <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-[10px] font-bold bg-sky-50 text-sky-700 border border-sky-200">
          <CheckCircle2 className="w-3 h-3 text-sky-600" />
          {row.status}
        </span>
      ),
    },
  ];

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
        <div>
          <div className="text-xs font-semibold text-sky-600 uppercase tracking-wider">
            Academic Coursework
          </div>
          <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight mt-0.5">
            Assignments & Submissions
          </h1>
          <p className="text-xs text-slate-500 mt-1">
            Submit algorithm assignments, attach code repositories or ZIP archives, and review faculty evaluations.
          </p>
        </div>
      </div>

      <DataTable
        columns={columns}
        data={assignments}
        loading={loading}
        searchPlaceholder="Filter assignments by title or course..."
        actions={(row) => (
          <button
            onClick={() => handleOpenSubmit(row)}
            className="px-3 py-1 bg-sky-600 hover:bg-sky-700 text-white rounded-lg text-xs font-semibold flex items-center gap-1 transition-all shadow-xs"
          >
            <UploadCloud className="w-3.5 h-3.5" />
            <span>Submit / Resubmit</span>
          </button>
        )}
      />

      {/* Submit Modal */}
      {submitModalOpen && selectedAssignment && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/60 backdrop-blur-xs">
          <div className="w-full max-w-lg bg-white rounded-2xl shadow-2xl border border-slate-200 overflow-hidden animate-in fade-in zoom-in-95">
            <div className="p-4 border-b border-slate-100 flex items-center justify-between bg-slate-50">
              <div>
                <h3 className="text-sm font-bold text-slate-900">
                  Submit Assignment: {selectedAssignment.title}
                </h3>
                <p className="text-[11px] text-slate-500">Max Marks: {selectedAssignment.maxMarks}</p>
              </div>
              <button onClick={() => setSubmitModalOpen(false)} className="text-slate-400 hover:text-slate-600">
                <X className="w-4 h-4" />
              </button>
            </div>

            <form onSubmit={handleSubmitSolution} className="p-5 space-y-3.5">
              {msg && (
                <div className={`p-2.5 rounded-xl text-xs flex items-center gap-2 ${msg.type === 'success' ? 'bg-emerald-50 text-emerald-800' : 'bg-rose-50 text-rose-800'}`}>
                  {msg.type === 'success' ? <CheckCircle2 className="w-4 h-4" /> : <AlertCircle className="w-4 h-4" />}
                  <span>{msg.text}</span>
                </div>
              )}

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">
                  Solution Text / Algorithm Explanation
                </label>
                <textarea
                  rows={4}
                  required
                  placeholder="Explain your approach, time complexity analysis, and test case results..."
                  value={submissionText}
                  onChange={(e) => setSubmissionText(e.target.value)}
                  className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">
                  Attachment File URL or GitHub Repository
                </label>
                <input
                  type="text"
                  placeholder="https://github.com/username/project or /submissions/solution.zip"
                  value={attachmentUrl}
                  onChange={(e) => setAttachmentUrl(e.target.value)}
                  className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800 font-mono"
                />
              </div>

              <div className="pt-2 flex justify-end gap-2 border-t border-slate-100">
                <button type="button" onClick={() => setSubmitModalOpen(false)} className="px-4 py-2 rounded-xl text-xs font-semibold text-slate-600 hover:bg-slate-100">
                  Cancel
                </button>
                <button type="submit" disabled={submitting} className="px-4 py-2 bg-sky-600 hover:bg-sky-700 text-white rounded-xl text-xs font-bold">
                  {submitting ? 'Submitting...' : 'Confirm Submission'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
