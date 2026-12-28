'use client';

import React, { useState, useEffect, useCallback } from 'react';
import { useRouter } from 'next/navigation';
import {
  CalendarCheck,
  FileCheck2,
  Timer,
  Award,
  ArrowRight,
  Clock,
  CheckCircle2,
} from 'lucide-react';
import apiClient from '@/lib/api';
import { useRealtimeRefresh } from '@/lib/realtime';
import StatCard from '@/components/shared/StatCard';
import { Assignment, OnlineExam, AuthUser, CourseGradeItem, StudentExamAttempt } from '@/lib/types';
import { getStoredUser, setStoredUser } from '@/lib/auth';

interface StudentOption {
  id: number;
  publicId: string;
  enrolmentNo: string;
  firstName: string;
  lastName?: string;
  currentSemester?: number;
}

export default function StudentDashboard() {
  const router = useRouter();
  const [user, setUser] = useState<AuthUser | null>(null);
  const [isStaffViewer, setIsStaffViewer] = useState(false);
  const [studentOptions, setStudentOptions] = useState<StudentOption[]>([]);
  const [selectedStudent, setSelectedStudent] = useState<StudentOption | null>(null);

  const [assignments, setAssignments] = useState<Assignment[]>([]);
  const [availableExams, setAvailableExams] = useState<OnlineExam[]>([]);
  const [publishedMarks, setPublishedMarks] = useState<CourseGradeItem[]>([]);
  const [examAttempts, setExamAttempts] = useState<StudentExamAttempt[]>([]);
  const [attendanceRate, setAttendanceRate] = useState<string>('0.0%');
  const [attendanceSubtitle, setAttendanceSubtitle] = useState<string>('Your recorded class attendance');
  const [sgpa, setSgpa] = useState<string>('—');
  const [cgpa, setCgpa] = useState<string>('—');
  const [resultStatus, setResultStatus] = useState<string>('PENDING');
  const [loading, setLoading] = useState(true);

  const loadStudentData = useCallback(async (studentId?: number, studentPublicId?: string) => {
    if (!studentId) {
      setAssignments([]);
      setAvailableExams([]);
      setPublishedMarks([]);
      setExamAttempts([]);
      setAttendanceRate('0.0%');
      setAttendanceSubtitle('No student profile selected');
      setSgpa('—');
      setCgpa('—');
      setResultStatus('PENDING');
      setLoading(false);
      return;
    }

    setLoading(true);
    try {
      const [asgnRes, examRes, gradeRes, attRes, attemptRes] = await Promise.all([
        apiClient.get(`/api/v1/assignments/student/${studentId}`).catch(() => null),
        apiClient.get(`/api/v1/online-exams/student/${studentId}/available`).catch(() => null),
        apiClient.get(`/api/v1/exams/gradesheet/student/${studentId}`).catch(() => null),
        studentPublicId
          ? apiClient.get(`/api/v1/attendance/students/${studentPublicId}/summary`).catch(() => null)
          : Promise.resolve(null),
        apiClient.get(`/api/v1/online-exams/attempts/student/${studentId}`).catch(() => null),
      ]);

      setAssignments(Array.isArray(asgnRes?.data?.data) ? asgnRes.data.data : []);
      setAvailableExams(Array.isArray(examRes?.data?.data) ? examRes.data.data : []);
      setExamAttempts(Array.isArray(attemptRes?.data?.data) ? attemptRes.data.data : []);

      const gradeData = gradeRes?.data?.data;
      if (gradeData) {
        setPublishedMarks(Array.isArray(gradeData.courses) ? gradeData.courses : []);
        setSgpa(gradeData.sgpa != null && Number(gradeData.sgpa) > 0 ? Number(gradeData.sgpa).toFixed(2) : '—');
        setCgpa(
          gradeData.cgpa != null && Number(gradeData.cgpa) > 0
            ? `${Number(gradeData.cgpa).toFixed(2)} / 10`
            : gradeData.sgpa != null && Number(gradeData.sgpa) > 0
            ? `${Number(gradeData.sgpa).toFixed(2)} / 10`
            : '—'
        );
        setResultStatus(gradeData.overallResult || 'PENDING');
      } else {
        setPublishedMarks([]);
        setSgpa('—');
        setCgpa('—');
        setResultStatus('PENDING');
      }

      if (Array.isArray(attRes?.data?.data)) {
        const items = attRes.data.data as Array<{
          totalSessions?: number;
          attendedSessions?: number;
          isShortage?: boolean;
          shortage?: boolean;
        }>;
        const totalSessions = items.reduce((acc, item) => acc + Number(item.totalSessions || 0), 0);
        const attendedSessions = items.reduce((acc, item) => acc + Number(item.attendedSessions || 0), 0);
        const shortageCourses = items.filter((item) => Boolean(item.isShortage ?? item.shortage)).length;
        if (totalSessions > 0) {
          const pct = ((attendedSessions / totalSessions) * 100).toFixed(1);
          setAttendanceRate(`${pct}%`);
          setAttendanceSubtitle(
            shortageCourses > 0
              ? `${attendedSessions}/${totalSessions} sessions · ${shortageCourses} shortage alert(s)`
              : `${attendedSessions}/${totalSessions} sessions attended`
          );
        } else {
          setAttendanceRate('0.0%');
          setAttendanceSubtitle('No attendance sessions recorded yet');
        }
      } else {
        setAttendanceRate('0.0%');
        setAttendanceSubtitle('No attendance sessions recorded yet');
      }
    } finally {
      setLoading(false);
    }
  }, []);

  useRealtimeRefresh(['ATTENDANCE', 'MARKS', 'EXAM', 'STUDENT', 'NOTICE'], () => {
    if (user?.studentId) {
      void loadStudentData(user.studentId, user.studentPublicId);
    }
  });

  useEffect(() => {
    async function init() {
      let currentUser = getStoredUser();
      try {
        const meRes = await apiClient.get('/api/v1/auth/me');
        if (meRes.data?.success && meRes.data?.data) {
          currentUser = { ...currentUser, ...meRes.data.data };
          if (currentUser) setStoredUser(currentUser);
        }
      } catch {
        // use stored user if /me fails
      }
      setUser(currentUser);

      let studentId = currentUser?.studentId;
      let studentPublicId = currentUser?.studentPublicId;
      if (!studentPublicId && currentUser?.enrolmentNo) {
        const stuRes = await apiClient
          .get(`/api/v1/students/enrolment/${encodeURIComponent(currentUser.enrolmentNo)}`)
          .catch(() => null);
        studentPublicId = stuRes?.data?.data?.publicId;
        studentId = studentId || stuRes?.data?.data?.id;
      }

      if (studentId) {
        setIsStaffViewer(false);
        await loadStudentData(studentId, studentPublicId);
      } else {
        setIsStaffViewer(true);
        const listRes = await apiClient
          .get('/api/v1/students', {
            params: { size: 100, ...(currentUser?.collegeId ? { collegeId: currentUser.collegeId } : {}) },
          })
          .catch(() => null);
        const list: StudentOption[] = listRes?.data?.data?.content || [];
        setStudentOptions(list);
        const first = list[0] || null;
        setSelectedStudent(first);
        await loadStudentData(first?.id, first?.publicId);
      }
    }
    void init();
  }, [loadStudentData]);

  const fullName = isStaffViewer && selectedStudent
    ? `${selectedStudent.firstName} ${selectedStudent.lastName || ''}`.trim()
    : user?.firstName
    ? `${user.firstName} ${user.lastName || ''}`.trim()
    : user?.username || 'Student';
  const latestExam = availableExams[0];
  const latestAssignment = assignments[0];

  return (
    <div className="erp-page space-y-6">
      {/* Student Banner */}
      <div className="bg-white rounded-[14px] p-6 sm:p-7 text-slate-900 border border-slate-200 shadow-[0_1px_2px_rgba(20,35,60,0.03)]">
        <div className="flex flex-col md:flex-row md:items-center justify-between gap-6">
          <div className="space-y-2">
            <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-blue-50 text-blue-800 text-xs font-semibold border border-blue-100">
              <span>Student Workspace</span>
              {(isStaffViewer ? selectedStudent?.enrolmentNo : user?.enrolmentNo) && (
                <>
                  <span>•</span>
                  <span className="font-mono">
                    {isStaffViewer ? selectedStudent?.enrolmentNo : user?.enrolmentNo}
                  </span>
                </>
              )}
            </div>
            <h1 className="text-2xl sm:text-[30px] font-bold tracking-tight text-slate-900">
              {isStaffViewer ? `Viewing: ${fullName}` : `Welcome back, ${fullName}!`}
            </h1>
            <p className="text-sm text-slate-600 max-w-xl">
              {user?.programName || user?.collegeName || 'Enrolled Learner'}
              {user?.rollNumber ? (
                <> · Roll: <span className="font-mono font-bold text-sky-300">{user.rollNumber}</span></>
              ) : null}
              {user?.currentSemester ? ` · Semester ${user.currentSemester}` : ''}
              {user?.sectionName ? ` (${user.sectionName})` : ''}
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-2.5">
            {isStaffViewer && studentOptions.length > 0 && (
              <select
                value={selectedStudent?.id || ''}
                onChange={(e) => {
                  const found = studentOptions.find((s) => s.id === Number(e.target.value)) || null;
                  setSelectedStudent(found);
                  void loadStudentData(found?.id, found?.publicId);
                }}
                className="px-3 py-2 rounded-lg bg-white text-slate-800 border border-slate-200 text-sm font-semibold"
              >
                {studentOptions.map((s) => (
                  <option key={s.id} value={s.id}>
                    {s.firstName} {s.lastName || ''} ({s.enrolmentNo})
                  </option>
                ))}
              </select>
            )}
            <button
              onClick={() => router.push('/student/online-exams')}
              className="erp-button px-3.5 bg-blue-700 hover:bg-blue-800 text-white text-xs font-semibold flex items-center gap-1.5 transition-all"
            >
              <Timer className="w-4 h-4" />
              <span>Enter Exam Lobby</span>
            </button>
            <button
              onClick={() => router.push('/student/assignments')}
              className="erp-button px-3.5 bg-white hover:bg-slate-50 text-slate-700 text-xs font-semibold flex items-center gap-1.5 transition-colors border border-slate-200"
            >
              <FileCheck2 className="w-4 h-4" />
              <span>My Assignments</span>
            </button>
          </div>
        </div>
      </div>

      {/* KPI Stats */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <StatCard
          title="Overall Attendance"
          value={loading ? '...' : attendanceRate}
          subtitle={attendanceSubtitle}
          icon={CalendarCheck}
          color="emerald"
          onClick={() => router.push('/student/attendance')}
        />
        <StatCard
          title="SGPA / CGPA"
          value={loading ? '...' : sgpa !== '—' ? `${sgpa} SGPA` : cgpa}
          subtitle={publishedMarks.length > 0 ? `Result: ${resultStatus} · ${publishedMarks.length} subject(s)` : 'Results pending declaration'}
          icon={Award}
          color="indigo"
          onClick={() => router.push('/student/results')}
        />
        <StatCard
          title="Published Assignments"
          value={loading ? '...' : assignments.length}
          subtitle={assignments.length > 0 ? `${assignments.length} active assignment(s)` : 'No assignments assigned yet'}
          icon={FileCheck2}
          color="sky"
          onClick={() => router.push('/student/assignments')}
        />
        <StatCard
          title="Active Exams"
          value={loading ? '...' : availableExams.length}
          subtitle={availableExams.length > 0 ? `${availableExams.length} scheduled exam(s)` : 'No active exams right now'}
          icon={Timer}
          color="amber"
          onClick={() => router.push('/student/online-exams')}
        />
      </div>

      {/* Declared Results & Online Exam Scores */}
      {(publishedMarks.length > 0 || examAttempts.length > 0) && (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
          <div className="bg-white p-5 rounded-2xl border border-slate-200/80 shadow-xs space-y-3">
            <div className="flex items-center justify-between">
              <h3 className="text-sm font-bold text-slate-900 flex items-center gap-1.5">
                <Award className="w-4 h-4 text-indigo-600" />
                <span>Declared Subject Marks &amp; SGPA</span>
              </h3>
              <button
                onClick={() => router.push('/student/results')}
                className="text-xs font-semibold text-indigo-600 hover:text-indigo-700"
              >
                Full Grade Sheet &rarr;
              </button>
            </div>
            {publishedMarks.length === 0 ? (
              <p className="text-xs text-slate-500">Faculty has not declared official marks for this semester yet.</p>
            ) : (
              <div className="space-y-2">
                {publishedMarks.slice(0, 5).map((m, idx) => (
                  <div key={idx} className="p-2.5 rounded-xl bg-slate-50 border border-slate-100 flex items-center justify-between text-xs">
                    <div>
                      <div className="font-bold text-slate-900">{m.courseCode} · {m.courseName}</div>
                      <div className="text-[11px] font-mono text-slate-500">
                        {m.marksObtained} / {m.maxMarks || 100} · {m.result}
                      </div>
                    </div>
                    <span className="px-2 py-0.5 rounded-full text-[11px] font-bold bg-indigo-50 text-indigo-700 border border-indigo-200">
                      {m.gradeLetter} ({m.gradePoint})
                    </span>
                  </div>
                ))}
              </div>
            )}
          </div>

          <div className="bg-white p-5 rounded-2xl border border-slate-200/80 shadow-xs space-y-3">
            <div className="flex items-center justify-between">
              <h3 className="text-sm font-bold text-slate-900 flex items-center gap-1.5">
                <CheckCircle2 className="w-4 h-4 text-emerald-600" />
                <span>Recent Online Exam Scores</span>
              </h3>
              <button
                onClick={() => router.push('/student/online-exams')}
                className="text-xs font-semibold text-emerald-600 hover:text-emerald-700"
              >
                Exam Lobby &rarr;
              </button>
            </div>
            {examAttempts.length === 0 ? (
              <p className="text-xs text-slate-500">No online exam attempts submitted yet.</p>
            ) : (
              <div className="space-y-2">
                {examAttempts.slice(0, 5).map((att) => (
                  <div key={att.id} className="p-2.5 rounded-xl bg-slate-50 border border-slate-100 flex items-center justify-between text-xs">
                    <div>
                      <div className="font-bold text-slate-900">{att.onlineExamTitle || `Online Exam #${att.onlineExamId}`}</div>
                      <div className="text-[11px] font-mono text-slate-500">{att.status}</div>
                    </div>
                    <span className="px-2 py-0.5 rounded-full text-[11px] font-mono font-bold bg-emerald-50 text-emerald-700 border border-emerald-200">
                      {att.score != null ? `${att.score} marks` : 'In Progress'}
                    </span>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      )}

      {/* Action Highlights */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
        <div className="bg-gradient-to-br from-indigo-900/10 via-white to-white p-5 rounded-2xl border border-indigo-100 shadow-xs flex flex-col justify-between hover:shadow-md transition-all">
          {latestExam ? (
            <>
              <div>
                <div className="flex items-center justify-between mb-2">
                  <span className="text-[10px] font-mono font-bold uppercase tracking-wider text-indigo-700 bg-indigo-50 px-2.5 py-0.5 rounded-full border border-indigo-200">
                    Examination Window {latestExam.status}
                  </span>
                  <span className="text-xs text-indigo-600 font-mono font-bold flex items-center gap-1">
                    <Clock className="w-3.5 h-3.5" />
                    {latestExam.durationMinutes} Minutes
                  </span>
                </div>
                <h3 className="text-base font-bold text-slate-900 mt-1">{latestExam.title}</h3>
                <p className="text-xs text-slate-600 mt-1 leading-relaxed">{latestExam.description}</p>
              </div>
              <div className="mt-4 pt-3 border-t border-slate-100 flex items-center justify-between">
                <span className="text-xs text-slate-500">
                  Pass marks: {latestExam.passMarks} / {latestExam.totalMarks}
                </span>
                <button
                  onClick={() => router.push('/student/online-exams')}
                  className="px-3.5 py-1.5 bg-indigo-600 hover:bg-indigo-700 text-white rounded-xl text-xs font-bold flex items-center gap-1 transition-all shadow-xs"
                >
                  <span>Take Test</span>
                  <ArrowRight className="w-3.5 h-3.5" />
                </button>
              </div>
            </>
          ) : (
            <div className="flex flex-col justify-between h-full">
              <div>
                <h3 className="text-base font-bold text-slate-900">Online Examinations</h3>
                <p className="text-xs text-slate-500 mt-1">
                  No online examinations are currently scheduled for your cohort.
                </p>
              </div>
              <div className="mt-4 pt-3 border-t border-slate-100 flex justify-end">
                <button
                  onClick={() => router.push('/student/online-exams')}
                  className="px-3.5 py-1.5 bg-indigo-600 hover:bg-indigo-700 text-white rounded-xl text-xs font-bold flex items-center gap-1"
                >
                  <span>Open Exam Lobby</span>
                  <ArrowRight className="w-3.5 h-3.5" />
                </button>
              </div>
            </div>
          )}
        </div>

        <div className="bg-gradient-to-br from-sky-900/10 via-white to-white p-5 rounded-2xl border border-sky-100 shadow-xs flex flex-col justify-between hover:shadow-md transition-all">
          {latestAssignment ? (
            <>
              <div>
                <div className="flex items-center justify-between mb-2">
                  <span className="text-[10px] font-mono font-bold uppercase tracking-wider text-sky-700 bg-sky-50 px-2.5 py-0.5 rounded-full border border-sky-200">
                    {latestAssignment.courseCode || 'Course'} · {latestAssignment.status}
                  </span>
                  <span className="text-xs text-slate-600 font-mono font-bold">
                    Max: {latestAssignment.maxMarks}
                  </span>
                </div>
                <h3 className="text-base font-bold text-slate-900 mt-1">{latestAssignment.title}</h3>
                <p className="text-xs text-slate-600 mt-1 leading-relaxed">{latestAssignment.description}</p>
              </div>
              <div className="mt-4 pt-3 border-t border-slate-100 flex items-center justify-between">
                <span className="text-xs text-slate-500">
                  Due: {new Date(latestAssignment.dueDate).toLocaleDateString()}
                </span>
                <button
                  onClick={() => router.push('/student/assignments')}
                  className="px-3.5 py-1.5 bg-sky-600 hover:bg-sky-700 text-white rounded-xl text-xs font-bold flex items-center gap-1 transition-all shadow-xs"
                >
                  <span>View Details</span>
                  <ArrowRight className="w-3.5 h-3.5" />
                </button>
              </div>
            </>
          ) : (
            <div className="flex flex-col justify-between h-full">
              <div>
                <h3 className="text-base font-bold text-slate-900">Course Assignments</h3>
                <p className="text-xs text-slate-500 mt-1">
                  No assignments have been published for your cohort yet.
                </p>
              </div>
              <div className="mt-4 pt-3 border-t border-slate-100 flex justify-end">
                <button
                  onClick={() => router.push('/student/assignments')}
                  className="px-3.5 py-1.5 bg-sky-600 hover:bg-sky-700 text-white rounded-xl text-xs font-bold flex items-center gap-1"
                >
                  <span>View Assignments</span>
                  <ArrowRight className="w-3.5 h-3.5" />
                </button>
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
