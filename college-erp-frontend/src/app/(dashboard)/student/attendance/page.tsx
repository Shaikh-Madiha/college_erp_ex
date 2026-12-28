'use client';

import React, { useState, useEffect, useCallback } from 'react';
import { CalendarCheck, CheckCircle2, AlertTriangle, ShieldCheck, Clock, RefreshCw } from 'lucide-react';
import apiClient from '@/lib/api';
import { useRealtimeRefresh } from '@/lib/realtime';
import StatCard from '@/components/shared/StatCard';
import { getStoredUser } from '@/lib/auth';

interface AttendanceSummaryItem {
  courseId: number;
  courseCode: string;
  courseName: string;
  totalSessions: number;
  attendedSessions: number;
  percentage: number;
  isShortage: boolean;
}

interface AttendanceHistoryItem {
  id: number;
  sessionDate: string;
  periodNumber: number;
  courseCode: string;
  courseName: string;
  sectionName?: string;
  facultyName?: string;
  topic?: string;
  status: string;
  remarks?: string;
}

interface StudentOption {
  publicId: string;
  enrolmentNo: string;
  firstName: string;
  lastName?: string;
}

const STATUS_BADGE: Record<string, string> = {
  PRESENT: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  ABSENT: 'bg-rose-50 text-rose-700 border-rose-200',
  LATE: 'bg-amber-50 text-amber-700 border-amber-200',
  ON_DUTY: 'bg-sky-50 text-sky-700 border-sky-200',
};

export default function StudentAttendancePage() {
  const [records, setRecords] = useState<AttendanceSummaryItem[]>([]);
  const [history, setHistory] = useState<AttendanceHistoryItem[]>([]);
  const [studentOptions, setStudentOptions] = useState<StudentOption[]>([]);
  const [selectedStudentPublicId, setSelectedStudentPublicId] = useState<string>('');
  const [isStaffViewer, setIsStaffViewer] = useState(false);
  const [loading, setLoading] = useState(true);

  const loadForStudent = useCallback(async (studentPublicId: string) => {
    if (!studentPublicId) {
      setRecords([]);
      setHistory([]);
      setLoading(false);
      return;
    }
    setLoading(true);
    try {
      const [sumRes, histRes] = await Promise.all([
        apiClient.get(`/api/v1/attendance/students/${studentPublicId}/summary`).catch(() => null),
        apiClient.get(`/api/v1/attendance/students/${studentPublicId}/history`).catch(() => null),
      ]);

      if (Array.isArray(sumRes?.data?.data)) {
        setRecords(
          sumRes.data.data.map((item: any) => ({
            courseId: item.courseId,
            courseCode: item.courseCode,
            courseName: item.courseName,
            totalSessions: Number(item.totalSessions || 0),
            attendedSessions: Number(item.attendedSessions || 0),
            percentage: Number(item.percentage ?? item.attendancePercentage ?? 0),
            isShortage: Boolean(item.isShortage ?? item.shortage ?? Number(item.percentage ?? 0) < 75),
          }))
        );
      } else {
        setRecords([]);
      }

      if (Array.isArray(histRes?.data?.data)) {
        setHistory(histRes.data.data);
      } else {
        setHistory([]);
      }
    } finally {
      setLoading(false);
    }
  }, []);

  useRealtimeRefresh(['ATTENDANCE', 'STUDENT'], () => {
    if (selectedStudentPublicId) {
      void loadForStudent(selectedStudentPublicId);
    }
  });

  useEffect(() => {
    async function init() {
      const user = getStoredUser();
      let studentPublicId = user?.studentPublicId || '';
      if (!studentPublicId && user?.enrolmentNo) {
        const stuRes = await apiClient
          .get(`/api/v1/students/enrolment/${encodeURIComponent(user.enrolmentNo)}`)
          .catch(() => null);
        studentPublicId = stuRes?.data?.data?.publicId || '';
      }

      if (studentPublicId) {
        setIsStaffViewer(false);
        setSelectedStudentPublicId(studentPublicId);
        await loadForStudent(studentPublicId);
      } else {
        setIsStaffViewer(true);
        const listRes = await apiClient
          .get('/api/v1/students', {
            params: { size: 100, ...(user?.collegeId ? { collegeId: user.collegeId } : {}) },
          })
          .catch(() => null);
        const list: StudentOption[] = listRes?.data?.data?.content || [];
        setStudentOptions(list);
        const firstId = list[0]?.publicId || '';
        setSelectedStudentPublicId(firstId);
        await loadForStudent(firstId);
      }
    }
    void init();
  }, [loadForStudent]);

  const totalConducted = records.reduce((acc, c) => acc + c.totalSessions, 0);
  const totalAttended = records.reduce((acc, c) => acc + c.attendedSessions, 0);
  const overallRate = totalConducted > 0 ? ((totalAttended / totalConducted) * 100).toFixed(1) : '0.0';
  const shortageCount = records.filter((r) => r.isShortage || r.percentage < 75).length;

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
        <div>
          <div className="text-xs font-semibold text-emerald-600 uppercase tracking-wider">
            Academic Attendance Tracking
          </div>
          <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight mt-0.5">
            Subject-Wise Attendance &amp; Period Log
          </h1>
          <p className="text-xs text-slate-500 mt-1">
            Attendance recorded for your classes.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          {isStaffViewer && studentOptions.length > 0 && (
            <select
              value={selectedStudentPublicId}
              onChange={(e) => {
                setSelectedStudentPublicId(e.target.value);
                void loadForStudent(e.target.value);
              }}
              className="px-3 py-1.5 rounded-xl bg-white border border-slate-200 text-xs font-semibold text-slate-800"
            >
              {studentOptions.map((s) => (
                <option key={s.publicId} value={s.publicId}>
                  {s.firstName} {s.lastName || ''} ({s.enrolmentNo})
                </option>
              ))}
            </select>
          )}
          <button
            type="button"
            onClick={() => void loadForStudent(selectedStudentPublicId)}
            className="p-2 rounded-xl border border-slate-200 bg-white hover:bg-slate-50 text-slate-600"
            title="Refresh attendance"
          >
            <RefreshCw className="w-3.5 h-3.5" />
          </button>
          <span
            className={`inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl text-xs font-bold border ${
              shortageCount > 0
                ? 'bg-rose-50 text-rose-700 border-rose-200'
                : 'bg-emerald-50 text-emerald-700 border-emerald-200'
            }`}
          >
            {shortageCount > 0 ? (
              <AlertTriangle className="w-4 h-4 text-rose-600" />
            ) : (
              <CheckCircle2 className="w-4 h-4 text-emerald-600" />
            )}
            <span>
              {totalConducted === 0
                ? 'No Attendance Sessions Yet'
                : shortageCount === 0
                ? 'Eligible for Term Examinations'
                : `${shortageCount} Subject(s) Below 75%`}
            </span>
          </span>
        </div>
      </div>

      {/* KPI Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
        <StatCard
          title="Overall Attendance Rate"
          value={`${overallRate}%`}
          subtitle={`${totalAttended} / ${totalConducted} Lectures Attended`}
          icon={CalendarCheck}
          color="emerald"
        />
        <StatCard
          title="Mandatory Threshold"
          value="75.0%"
          subtitle="University Statutory Minimum"
          icon={ShieldCheck}
          color="sky"
        />
        <StatCard
          title="Shortage Risk"
          value={`${shortageCount} Subjects`}
          subtitle={shortageCount === 0 ? 'No shortage alerts' : 'Attendance below 75% threshold'}
          icon={AlertTriangle}
          color="indigo"
        />
      </div>

      {/* Course Breakdown Cards */}
      <div className="space-y-3">
        <h2 className="text-sm font-bold text-slate-800 uppercase tracking-wider">
          Enrolled Course Summary
        </h2>

        {loading ? (
          <div className="p-8 text-center bg-white rounded-2xl border border-slate-200 text-xs text-slate-500">
            Loading attendance records...
          </div>
        ) : records.length === 0 ? (
          <div className="p-8 text-center bg-white rounded-2xl border border-slate-200 text-xs text-slate-500">
            No attendance sessions have been recorded for this student yet.
          </div>
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {records.map((item) => {
              const shortage = item.isShortage || item.percentage < 75;
              return (
                <div
                  key={item.courseId || item.courseCode}
                  className="bg-white p-5 rounded-2xl border border-slate-200/80 shadow-xs flex flex-col justify-between hover:shadow-md transition-all"
                >
                  <div>
                    <div className="flex items-center justify-between mb-2">
                      <span className="font-mono text-xs font-bold text-sky-700 bg-sky-50 px-2 py-0.5 rounded border border-sky-100">
                        {item.courseCode}
                      </span>
                      <span
                        className={`font-mono text-xs font-bold px-2 py-0.5 rounded border ${
                          shortage
                            ? 'text-rose-700 bg-rose-50 border-rose-200'
                            : 'text-emerald-700 bg-emerald-50 border-emerald-200'
                        }`}
                      >
                        {item.percentage.toFixed(1)}%
                      </span>
                    </div>

                    <h3 className="text-sm font-bold text-slate-900">{item.courseName}</h3>
                  </div>

                  <div className="mt-4 pt-3 border-t border-slate-100">
                    <div className="flex items-center justify-between text-xs text-slate-600 mb-1.5">
                      <span>
                        Sessions: <strong className="text-slate-800">{item.attendedSessions}</strong> /{' '}
                        {item.totalSessions}
                      </span>
                      <span
                        className={`text-[11px] font-semibold ${
                          shortage ? 'text-rose-600' : 'text-emerald-600'
                        }`}
                      >
                        {shortage ? 'Shortage (< 75%)' : 'Eligible'}
                      </span>
                    </div>
                    <div className="w-full h-2 bg-slate-100 rounded-full overflow-hidden">
                      <div
                        className={`h-full rounded-full ${shortage ? 'bg-rose-500' : 'bg-emerald-500'}`}
                        style={{ width: `${Math.min(100, item.percentage)}%` }}
                      />
                    </div>
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </div>

      {/* Period-by-Period Live Log */}
      <div className="bg-white rounded-2xl border border-slate-200/80 shadow-xs overflow-hidden">
        <div className="p-4 border-b border-slate-100 bg-slate-50/50 flex items-center justify-between">
          <span className="text-xs font-bold text-slate-800 uppercase tracking-wider flex items-center gap-1.5">
            <Clock className="w-3.5 h-3.5 text-emerald-600" />
            <span>Period-by-Period Attendance History</span>
          </span>
          <span className="text-[11px] font-mono text-slate-500">{history.length} record(s)</span>
        </div>

        {loading ? (
          <div className="p-8 text-center text-xs text-slate-500">Loading period logs...</div>
        ) : history.length === 0 ? (
          <div className="p-8 text-center text-xs text-slate-500">
            No period attendance entries saved yet. When faculty marks attendance, it will appear here instantly.
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs text-slate-600">
              <thead className="bg-slate-50 text-[11px] font-semibold text-slate-500 uppercase tracking-wider border-b border-slate-100">
                <tr>
                  <th className="px-4 py-3">Date &amp; Period</th>
                  <th className="px-4 py-3">Course</th>
                  <th className="px-4 py-3">Topic / Faculty</th>
                  <th className="px-4 py-3">Status</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {history.map((h) => (
                  <tr key={h.id} className="hover:bg-slate-50/70">
                    <td className="px-4 py-3">
                      <div className="font-mono font-bold text-slate-900">{h.sessionDate}</div>
                      <div className="text-[11px] text-slate-500">Period {h.periodNumber}</div>
                    </td>
                    <td className="px-4 py-3">
                      <div className="font-bold text-slate-800">{h.courseCode}</div>
                      <div className="text-[11px] text-slate-500">{h.courseName}</div>
                    </td>
                    <td className="px-4 py-3">
                      <div className="text-slate-800">{h.topic || 'Classroom Lecture'}</div>
                      <div className="text-[11px] text-slate-500">{h.facultyName || 'Faculty'}</div>
                    </td>
                    <td className="px-4 py-3">
                      <span
                        className={`px-2.5 py-0.5 rounded-full text-[10px] font-bold border ${
                          STATUS_BADGE[h.status] || 'bg-slate-100 text-slate-700 border-slate-200'
                        }`}
                      >
                        {h.status.replace('_', ' ')}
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
