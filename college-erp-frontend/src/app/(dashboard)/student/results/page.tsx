'use client';

import React, { useState, useEffect } from 'react';
import { Award, CheckCircle2, Sparkles } from 'lucide-react';
import apiClient from '@/lib/api';
import { useRealtimeRefresh } from '@/lib/realtime';
import StatCard from '@/components/shared/StatCard';
import { getStoredUser } from '@/lib/auth';
import { CourseGradeItem } from '@/lib/types';

interface StudentOption {
  id: number;
  enrolmentNo: string;
  firstName: string;
  lastName?: string;
  currentSemester?: number;
}

export default function StudentResultsPage() {
  const [courses, setCourses] = useState<CourseGradeItem[]>([]);
  const [studentOptions, setStudentOptions] = useState<StudentOption[]>([]);
  const [selectedStudentId, setSelectedStudentId] = useState<number | null>(null);
  const [isStaffViewer, setIsStaffViewer] = useState(false);
  const [semesterNumber, setSemesterNumber] = useState<number>(1);
  const [sgpa, setSgpa] = useState<string>('—');
  const [cgpa, setCgpa] = useState<string>('—');
  const [status, setStatus] = useState<string>('PENDING');
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    async function init() {
      const user = getStoredUser();
      if (user?.currentSemester) {
        setSemesterNumber(user.currentSemester);
      }
      if (user?.studentId) {
        setIsStaffViewer(false);
        setSelectedStudentId(user.studentId);
      } else {
        setIsStaffViewer(true);
        const listRes = await apiClient
          .get('/api/v1/students', {
            params: { size: 100, ...(user?.collegeId ? { collegeId: user.collegeId } : {}) },
          })
          .catch(() => null);
        const list: StudentOption[] = listRes?.data?.data?.content || [];
        setStudentOptions(list);
        if (list[0]) {
          setSelectedStudentId(list[0].id);
          if (list[0].currentSemester) setSemesterNumber(list[0].currentSemester);
        } else {
          setLoading(false);
        }
      }
    }
    void init();
  }, []);

  useEffect(() => {
    async function loadResults() {
      if (!selectedStudentId) {
        setCourses([]);
        return;
      }
      setLoading(true);
      try {
        const res = await apiClient
          .get(`/api/v1/exams/gradesheet/student/${selectedStudentId}`, {
            params: { semesterNumber },
          })
          .catch(() => null);
        const data = res?.data?.data;
        if (data) {
          setCourses(Array.isArray(data.courses) ? data.courses : []);
          setSgpa(data.sgpa != null && Number(data.sgpa) > 0 ? Number(data.sgpa).toFixed(2) : '—');
          setCgpa(data.cgpa != null && Number(data.cgpa) > 0 ? `${Number(data.cgpa).toFixed(2)} / 10` : '—');
          setStatus(data.overallResult || 'PENDING');
        }
      } finally {
        setLoading(false);
      }
    }
    void loadResults();
  }, [selectedStudentId, semesterNumber]);

  useRealtimeRefresh(['MARKS', 'EXAM', 'STUDENT'], () => {
    if (!selectedStudentId) return;
    apiClient
      .get(`/api/v1/exams/gradesheet/student/${selectedStudentId}`, { params: { semesterNumber } })
      .then((res) => {
        const data = res?.data?.data;
        if (data) {
          setCourses(Array.isArray(data.courses) ? data.courses : []);
          setSgpa(data.sgpa != null && Number(data.sgpa) > 0 ? Number(data.sgpa).toFixed(2) : '—');
          setCgpa(data.cgpa != null && Number(data.cgpa) > 0 ? `${Number(data.cgpa).toFixed(2)} / 10` : '—');
          setStatus(data.overallResult || 'PENDING');
        }
      })
      .catch(() => null);
  });

  const totalCredits = courses.reduce((acc, c) => acc + (c.isNonGraded ? 0 : c.credits || 0), 0);

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
        <div>
          <div className="text-xs font-semibold text-indigo-600 uppercase tracking-wider">
            Academic Performance
          </div>
          <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight mt-0.5">
            Semester Grade Card & SGPA Evaluation
          </h1>
          <p className="text-xs text-slate-500 mt-1">
            Your published examination grades and credit summary.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          {isStaffViewer && studentOptions.length > 0 && (
            <select
              value={selectedStudentId || ''}
              onChange={(e) => setSelectedStudentId(Number(e.target.value))}
              className="px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs font-bold text-slate-700"
            >
              {studentOptions.map((s) => (
                <option key={s.id} value={s.id}>
                  {s.firstName} {s.lastName || ''} ({s.enrolmentNo})
                </option>
              ))}
            </select>
          )}
          <select
            value={semesterNumber}
            onChange={(e) => setSemesterNumber(Number(e.target.value))}
            className="px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs font-bold text-slate-700"
          >
            {[1, 2, 3, 4, 5, 6, 7, 8].map((s) => (
              <option key={s} value={s}>
                Semester {s}
              </option>
            ))}
          </select>
        </div>
      </div>

      {/* KPI Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
        <StatCard
          title="Current SGPA"
          value={sgpa}
          subtitle={`Graded Credits: ${totalCredits}`}
          icon={Award}
          color="indigo"
        />
        <StatCard
          title="Cumulative CGPA"
          value={cgpa}
          subtitle="Published academic standing"
          icon={Sparkles}
          color="emerald"
        />
        <StatCard
          title="Result Status"
          value={status}
          subtitle={courses.length > 0 ? `${courses.length} course(s) published` : 'No published results yet'}
          icon={CheckCircle2}
          color="sky"
        />
      </div>

      {/* Course Scorecard Table */}
      <div className="bg-white rounded-2xl border border-slate-200/80 shadow-xs overflow-hidden">
        <div className="p-4 border-b border-slate-100 bg-slate-50/50 flex items-center justify-between">
          <span className="text-xs font-bold text-slate-800 uppercase tracking-wider">
            Course Grades · Semester {semesterNumber}
          </span>
          <span className="text-xs font-bold text-slate-600 bg-slate-100 px-2.5 py-0.5 rounded-full border border-slate-200">
            {status}
          </span>
        </div>

        {loading ? (
          <div className="p-8 text-center text-xs text-slate-500">Loading examination results...</div>
        ) : courses.length === 0 ? (
          <div className="p-8 text-center text-xs text-slate-500">
            No published examination marks for Semester {semesterNumber} yet.
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs text-slate-600">
              <thead className="bg-slate-50 text-[11px] font-semibold text-slate-500 uppercase tracking-wider border-b border-slate-100">
                <tr>
                  <th className="px-4 py-3.5">Course Code & Name</th>
                  <th className="px-4 py-3.5">Credits</th>
                  <th className="px-4 py-3.5">Marks</th>
                  <th className="px-4 py-3.5">Grade Point</th>
                  <th className="px-4 py-3.5">Letter Grade</th>
                  <th className="px-4 py-3.5">Outcome</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {courses.map((c, idx) => (
                  <tr key={idx} className="hover:bg-slate-50/70">
                    <td className="px-4 py-3.5">
                      <span className="font-bold text-slate-900">{c.courseCode}</span>
                      <span className="text-slate-600 block text-[11px]">{c.courseName}</span>
                    </td>
                    <td className="px-4 py-3.5 font-mono font-semibold">
                      {c.isNonGraded ? 'Non-Graded' : c.credits}
                    </td>
                    <td className="px-4 py-3.5 font-mono">
                      {c.marksObtained} / {c.maxMarks || 100}
                    </td>
                    <td className="px-4 py-3.5 font-mono font-bold text-indigo-700">
                      {c.isNonGraded ? '—' : c.gradePoint}
                    </td>
                    <td className="px-4 py-3.5">
                      <span className="px-2 py-0.5 rounded-full text-[11px] font-bold bg-indigo-50 text-indigo-700 border border-indigo-200">
                        {c.gradeLetter}
                      </span>
                    </td>
                    <td className="px-4 py-3.5">
                      <span
                        className={`px-2 py-0.5 rounded-full text-[10px] font-bold border ${
                          c.result === 'PASS'
                            ? 'bg-emerald-50 text-emerald-700 border-emerald-200'
                            : 'bg-rose-50 text-rose-700 border-rose-200'
                        }`}
                      >
                        {c.result}
                      </span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
