'use client';

import React, { useState, useEffect } from 'react';
import { Calendar, Clock, Award, CheckCircle2 } from 'lucide-react';
import apiClient from '@/lib/api';
import { getStoredUser } from '@/lib/auth';
import { CourseExam } from '@/lib/types';

export default function StudentExamSchedulePage() {
  const [exams, setExams] = useState<CourseExam[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const user = getStoredUser();
    if (!user?.studentId) {
      setLoading(false);
      return;
    }
    apiClient
      .get(`/api/v1/exams/schedule/student/${user.studentId}`)
      .then((res) => setExams(res.data?.data || []))
      .catch(() => setExams([]))
      .finally(() => setLoading(false));
  }, []);

  return (
    <div className="space-y-6">
      <div>
        <div className="text-xs font-semibold text-indigo-600 uppercase tracking-wider">
          Examination Timetable
        </div>
        <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight mt-0.5">
          My Semester Exam Schedule
        </h1>
        <p className="text-xs text-slate-500 mt-1">
          Official scheduled examinations, date sheet, passing thresholds, and result publication status.
        </p>
      </div>

      <div className="bg-white rounded-2xl border border-slate-200/80 shadow-xs overflow-hidden">
        {loading ? (
          <div className="p-8 text-center text-xs text-slate-500">Loading your exam schedule...</div>
        ) : exams.length === 0 ? (
          <div className="p-8 text-center text-xs text-slate-500 flex flex-col items-center gap-2">
            <Calendar className="w-6 h-6 text-slate-300" />
            <span>No examinations scheduled for your current semester yet.</span>
          </div>
        ) : (
          <div className="divide-y divide-slate-100">
            {exams.map((ex) => (
              <div key={ex.id} className="p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-4 hover:bg-slate-50/50">
                <div className="space-y-1">
                  <div className="flex items-center gap-2">
                    <span className="text-xs font-mono font-bold px-2 py-0.5 rounded bg-indigo-50 text-indigo-700 border border-indigo-100">
                      {ex.courseCode}
                    </span>
                    <span className="text-sm font-bold text-slate-900">{ex.courseName}</span>
                    {ex.isNonGraded && (
                      <span className="text-[10px] font-bold px-2 py-0.5 rounded bg-slate-100 text-slate-600">
                        Non-Graded
                      </span>
                    )}
                  </div>
                  <div className="text-xs text-slate-500 flex flex-wrap items-center gap-3">
                    <span className="inline-flex items-center gap-1">
                      <Award className="w-3.5 h-3.5 text-slate-400" />
                      {ex.examTermName}
                    </span>
                    <span>· Max Marks: <strong className="font-mono">{ex.maxMarks}</strong></span>
                    <span>· Passing: <strong className="font-mono">{ex.passingMarks}</strong></span>
                    <span>· Weightage: <strong className="font-mono">{ex.weightage}%</strong></span>
                  </div>
                </div>

                <div className="flex items-center gap-3">
                  <div className="text-right">
                    <div className="text-xs font-bold text-slate-800 flex items-center gap-1 justify-end">
                      <Clock className="w-3.5 h-3.5 text-indigo-600" />
                      <span className="font-mono">{ex.examDate || 'Date TBA'}</span>
                    </div>
                    <div className="text-[11px] text-slate-400 mt-0.5 flex items-center gap-1 justify-end">
                      <CheckCircle2 className="w-3 h-3 text-emerald-600" />
                      <span>Status: {ex.resultStatus || 'SCHEDULED'}</span>
                    </div>
                  </div>
                </div>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
