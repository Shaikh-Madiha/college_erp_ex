'use client';

import React, { useState, useEffect, useCallback } from 'react';
import { CheckCircle2, Save, Users, AlertTriangle } from 'lucide-react';
import apiClient from '@/lib/api';
import { getStoredUser } from '@/lib/auth';

interface StudentRosterItem {
  id: number;
  enrolmentNo: string;
  rollNumber: string;
  name: string;
  status: 'PRESENT' | 'ABSENT' | 'LATE' | 'ON_DUTY';
  remarks?: string;
  version?: number;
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
  programName?: string;
}

interface FacultyOption {
  id: number;
  employeeId?: string;
  firstName: string;
  lastName?: string;
}

export default function PeriodAttendancePage() {
  const [courses, setCourses] = useState<CourseOption[]>([]);
  const [sections, setSections] = useState<SectionOption[]>([]);
  const [facultyList, setFacultyList] = useState<FacultyOption[]>([]);
  const [selectedFacultyId, setSelectedFacultyId] = useState<number | ''>('');
  const [selectedCourseId, setSelectedCourseId] = useState<number | ''>('');
  const [selectedSectionId, setSelectedSectionId] = useState<number | ''>('');
  const [period, setPeriod] = useState(1);
  const [sessionDate, setSessionDate] = useState(new Date().toISOString().split('T')[0]);
  const [topic, setTopic] = useState('');
  const [roster, setRoster] = useState<StudentRosterItem[]>([]);
  const [existingSessionPublicId, setExistingSessionPublicId] = useState<string | null>(null);
  const [existingSessionStatus, setExistingSessionStatus] = useState<string | null>(null);
  const [shortageCount, setShortageCount] = useState<number>(0);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [savedMsg, setSavedMsg] = useState<string | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const findExistingSession = useCallback(
    async (courseId: number | '', sectionId: number | '', date: string, periodNum: number) => {
      if (!courseId || !sectionId || !date) return null;
      const user = getStoredUser();
      const params: Record<string, any> = {
        courseId: Number(courseId),
        sectionId: Number(sectionId),
        sessionDate: date,
        size: 100,
      };
      if (user?.collegeId) params.collegeId = user.collegeId;
      const listRes = await apiClient.get('/api/v1/attendance/sessions', { params });
      const sessions = listRes.data?.data?.content || listRes.data?.data || [];
      if (!Array.isArray(sessions)) return null;
      const match = sessions.find((s: any) => Number(s.periodNumber) === Number(periodNum));
      if (!match?.publicId) return null;
      const detailRes = await apiClient.get(`/api/v1/attendance/sessions/${match.publicId}`);
      return detailRes.data?.data || null;
    },
    []
  );

  const applySessionToRoster = useCallback((sessionData: any) => {
    setExistingSessionPublicId(sessionData?.publicId || null);
    setExistingSessionStatus(sessionData?.status || null);
    setTopic(sessionData?.topic || '');
    const recordList = Array.isArray(sessionData?.records) ? sessionData.records : [];
    const byStudentId = new Map<number, any>();
    for (const r of recordList) {
      byStudentId.set(Number(r.studentId), r);
    }
    setRoster((prev) =>
      prev.map((student) => {
        const rec = byStudentId.get(student.id);
        if (!rec) return { ...student, version: undefined };
        return {
          ...student,
          status: (rec.status || 'ABSENT') as StudentRosterItem['status'],
          remarks: rec.remarks || '',
          version: typeof rec.version === 'number' ? rec.version : undefined,
        };
      })
    );
  }, []);

  const loadRoster = useCallback(async (sectionId?: number | '') => {
    const user = getStoredUser();
    setLoading(true);
    try {
      const params: Record<string, any> = { size: 100 };
      if (user?.collegeId) params.collegeId = user.collegeId;
      if (sectionId) params.sectionId = sectionId;

      const res = await apiClient.get('/api/v1/students', { params });
      const list = res.data?.data?.content || res.data?.data || [];
      if (Array.isArray(list)) {
        setRoster(
          list.map((s: any) => ({
            id: s.id,
            enrolmentNo: s.enrolmentNo,
            rollNumber: s.rollNumber || '—',
            name: `${s.firstName} ${s.lastName || ''}`.trim(),
            status: 'PRESENT',
          }))
        );
      } else {
        setRoster([]);
      }
    } catch {
      setRoster([]);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    const user = getStoredUser();
    async function init() {
      const [coursesRes, sectionsRes, allocRes, facRes] = await Promise.all([
        apiClient.get('/api/v1/academic/subjects', { params: { size: 100, ...(user?.collegeId ? { collegeId: user.collegeId } : {}) } }).catch(() => null),
        apiClient.get('/api/v1/sections', { params: { size: 100, ...(user?.collegeId ? { collegeId: user.collegeId } : {}) } }).catch(() => null),
        user?.facultyId
          ? apiClient.get(`/api/v1/academic/subjects/allocations/faculty/${user.facultyId}`).catch(() => null)
          : Promise.resolve(null),
        !user?.facultyId
          ? apiClient.get('/api/v1/faculty', { params: { size: 100, ...(user?.collegeId ? { collegeId: user.collegeId } : {}) } }).catch(() => null)
          : Promise.resolve(null),
      ]);

      const courseList: CourseOption[] = coursesRes?.data?.data?.content || coursesRes?.data?.data || [];
      const allocList = allocRes?.data?.data || [];
      const sectionList: SectionOption[] = sectionsRes?.data?.data?.content || sectionsRes?.data?.data || [];
      const fList: FacultyOption[] = facRes?.data?.data?.content || facRes?.data?.data || [];

      setCourses(courseList);
      setSections(sectionList);
      setFacultyList(fList);
      setSelectedFacultyId(user?.facultyId || fList[0]?.id || '');

      const initialCourseId = allocList[0]?.courseId || courseList[0]?.id || '';
      const initialSectionId = allocList[0]?.sectionId || sectionList[0]?.id || '';
      setSelectedCourseId(initialCourseId);
      setSelectedSectionId(initialSectionId);

      await loadRoster(initialSectionId);
    }
    init();
  }, [loadRoster]);

  useEffect(() => {
    if (!selectedCourseId || !selectedSectionId || !sessionDate) {
      setExistingSessionPublicId(null);
      setExistingSessionStatus(null);
      return;
    }
    let cancelled = false;
    findExistingSession(selectedCourseId, selectedSectionId, sessionDate, period)
      .then((sessionData) => {
        if (cancelled) return;
        if (sessionData) {
          applySessionToRoster(sessionData);
        } else {
          setExistingSessionPublicId(null);
          setExistingSessionStatus(null);
          setRoster((prev) => prev.map((s) => ({ ...s, version: undefined })));
        }
      })
      .catch(() => {
        if (!cancelled) {
          setExistingSessionPublicId(null);
          setExistingSessionStatus(null);
        }
      });
    return () => {
      cancelled = true;
    };
  }, [selectedCourseId, selectedSectionId, sessionDate, period, loading, findExistingSession, applySessionToRoster]);

  useEffect(() => {
    if (!selectedCourseId && !selectedSectionId) return;
    apiClient
      .get('/api/v1/attendance/shortage-alerts', {
        params: {
          ...(selectedCourseId ? { courseId: selectedCourseId } : {}),
          ...(selectedSectionId ? { sectionId: selectedSectionId } : {}),
        },
      })
      .then((res) => {
        const list = res.data?.data;
        setShortageCount(Array.isArray(list) ? list.length : 0);
      })
      .catch(() => setShortageCount(0));
  }, [selectedCourseId, selectedSectionId]);

  const presentCount = roster.filter((r) => r.status === 'PRESENT' || r.status === 'LATE' || r.status === 'ON_DUTY').length;
  const attendancePercentage = roster.length > 0 ? ((presentCount / roster.length) * 100).toFixed(1) : '0.0';

  const handleStatusChange = (id: number, newStatus: StudentRosterItem['status']) => {
    setRoster((prev) => prev.map((s) => (s.id === id ? { ...s, status: newStatus } : s)));
  };

  const handleMarkAllPresent = () => {
    setRoster((prev) => prev.map((s) => ({ ...s, status: 'PRESENT' })));
  };

  const handleSaveSession = async () => {
    const user = getStoredUser();
    const effectiveFacultyId = user?.facultyId || (selectedFacultyId ? Number(selectedFacultyId) : undefined);
    if (!effectiveFacultyId) {
      setErrorMsg('Please select a faculty member before submitting attendance.');
      return;
    }
    if (!selectedCourseId || !selectedSectionId) {
      setErrorMsg('Please select both a Course and a Section before submitting attendance.');
      return;
    }
    if (roster.length === 0) {
      setErrorMsg('No students available in the selected section to mark attendance.');
      return;
    }

    setSaving(true);
    setSavedMsg(null);
    setErrorMsg(null);

    try {
      let targetSessionPublicId = existingSessionPublicId;
      let isUpdate = Boolean(targetSessionPublicId);

      if (!targetSessionPublicId) {
        const preExisting = await findExistingSession(selectedCourseId, selectedSectionId, sessionDate, period);
        if (preExisting?.publicId) {
          targetSessionPublicId = preExisting.publicId;
          isUpdate = true;
          applySessionToRoster(preExisting);
        }
      }

      if (!targetSessionPublicId) {
        try {
          const sessionRes = await apiClient.post('/api/v1/attendance/sessions', {
            collegeId: user?.collegeId,
            courseId: Number(selectedCourseId),
            sectionId: Number(selectedSectionId),
            facultyId: effectiveFacultyId,
            sessionDate,
            periodNumber: period,
            topic: topic.trim(),
          });
          targetSessionPublicId = sessionRes.data?.data?.publicId;
        } catch (createErr: any) {
          const msg = String(createErr?.response?.data?.message || '');
          if (createErr?.response?.status === 400 && msg.toLowerCase().includes('already exists')) {
            const fallback = await findExistingSession(selectedCourseId, selectedSectionId, sessionDate, period);
            if (fallback?.publicId) {
              targetSessionPublicId = fallback.publicId;
              isUpdate = true;
            } else {
              throw createErr;
            }
          } else {
            throw createErr;
          }
        }
      }

      if (!targetSessionPublicId) {
        throw new Error('Attendance session created without a session identifier.');
      }

      const markRes = await apiClient.post(`/api/v1/attendance/sessions/${targetSessionPublicId}/mark`, {
        records: roster.map((r) => ({
          studentId: r.id,
          status: r.status,
          remarks: r.remarks || '',
          ...(typeof r.version === 'number' ? { version: r.version } : {}),
        })),
      });

      const updatedSession = markRes.data?.data;
      if (updatedSession) {
        applySessionToRoster(updatedSession);
      } else {
        setExistingSessionPublicId(targetSessionPublicId);
      }

      setSavedMsg(
        `Period ${period} attendance was ${isUpdate ? 'updated' : 'marked'} (${presentCount}/${roster.length} present).`
      );
    } catch (err: any) {
      if (err?.response?.status === 409) {
        setErrorMsg(
          err.response?.data?.message ||
            'Another user updated this attendance session concurrently. The latest records have been reloaded.'
        );
        const latest = await findExistingSession(selectedCourseId, selectedSectionId, sessionDate, period).catch(() => null);
        if (latest) applySessionToRoster(latest);
      } else {
        setErrorMsg(err.response?.data?.message || err.message || 'Failed to save attendance session');
      }
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
        <div>
          <div className="text-xs font-semibold text-emerald-600 uppercase tracking-wider">
            Attendance Engine
          </div>
          <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight mt-0.5">
            Period-Wise Classroom Attendance
          </h1>
          <p className="text-xs text-slate-500 mt-1">
            Select a course and section, then record attendance for the class.
          </p>
        </div>

        <div className="flex items-center gap-2">
          <button
            onClick={handleMarkAllPresent}
            disabled={roster.length === 0}
            className="px-3.5 py-2 rounded-xl border border-slate-200 bg-white hover:bg-slate-50 disabled:opacity-50 text-slate-700 text-xs font-semibold flex items-center gap-1.5 transition-colors"
          >
            <CheckCircle2 className="w-4 h-4 text-emerald-600" />
            <span>Mark All Present</span>
          </button>
          <button
            onClick={handleSaveSession}
            disabled={saving || roster.length === 0}
            className="px-4 py-2 bg-emerald-600 hover:bg-emerald-700 disabled:opacity-50 text-white rounded-xl text-xs font-bold shadow-sm shadow-emerald-600/20 flex items-center gap-1.5 transition-all"
          >
            <Save className="w-4 h-4" />
            <span>
              {saving
                ? 'Submitting...'
                : existingSessionPublicId
                ? 'Update Existing Session'
                : 'Submit Session Roster'}
            </span>
          </button>
        </div>
      </div>

      {savedMsg && (
        <div className="p-3.5 rounded-xl bg-emerald-50 text-emerald-800 border border-emerald-200 text-xs flex items-center gap-2">
          <CheckCircle2 className="w-4 h-4 text-emerald-600 flex-shrink-0" />
          <span>{savedMsg}</span>
        </div>
      )}

      {errorMsg && (
        <div className="p-3.5 rounded-xl bg-rose-50 text-rose-800 border border-rose-200 text-xs">
          {errorMsg}
        </div>
      )}

      {/* Session Controls Card */}
      <div className="bg-white rounded-2xl border border-slate-200/80 shadow-xs p-5 grid grid-cols-1 md:grid-cols-3 gap-4">
        {facultyList.length > 0 && (
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">Faculty Member</label>
            <select
              value={selectedFacultyId}
              onChange={(e) => setSelectedFacultyId(e.target.value ? Number(e.target.value) : '')}
              className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs text-slate-800"
            >
              {facultyList.map((f) => (
                <option key={f.id} value={f.id}>
                  {f.firstName} {f.lastName || ''} {f.employeeId ? `(${f.employeeId})` : ''}
                </option>
              ))}
            </select>
          </div>
        )}
        <div>
          <label className="block text-xs font-semibold text-slate-700 mb-1">Course / Subject</label>
          <select
            value={selectedCourseId}
            onChange={(e) => setSelectedCourseId(e.target.value ? Number(e.target.value) : '')}
            className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs text-slate-800"
          >
            <option value="">Select course...</option>
            {courses.map((c) => (
              <option key={c.id} value={c.id}>
                {c.code} — {c.name}
              </option>
            ))}
          </select>
        </div>

        <div>
          <label className="block text-xs font-semibold text-slate-700 mb-1">Class Section</label>
          <select
            value={selectedSectionId}
            onChange={(e) => {
              const val = e.target.value ? Number(e.target.value) : '';
              setSelectedSectionId(val);
              void loadRoster(val);
            }}
            className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs text-slate-800"
          >
            <option value="">All sections...</option>
            {sections.map((sec) => (
              <option key={sec.id} value={sec.id}>
                {sec.name}{sec.semesterNumber ? ` (Sem ${sec.semesterNumber})` : ''}
              </option>
            ))}
          </select>
        </div>

        <div>
          <label className="block text-xs font-semibold text-slate-700 mb-1">Lecture Date</label>
          <input
            type="date"
            value={sessionDate}
            onChange={(e) => setSessionDate(e.target.value)}
            className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs text-slate-800 font-mono"
          />
        </div>

        <div>
          <label className="block text-xs font-semibold text-slate-700 mb-1">Academic Period</label>
          <select
            value={period}
            onChange={(e) => setPeriod(Number(e.target.value))}
            className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs text-slate-800"
          >
            <option value={1}>Period 1 (09:00 - 10:00)</option>
            <option value={2}>Period 2 (10:15 - 11:15)</option>
            <option value={3}>Period 3 (11:30 - 12:30)</option>
            <option value={4}>Period 4 (14:00 - 15:30)</option>
          </select>
        </div>

        <div className="md:col-span-2">
          <label className="block text-xs font-semibold text-slate-700 mb-1">Lecture Topic Delivered</label>
          <input
            type="text"
            placeholder="Enter topic delivered in this period..."
            value={topic}
            onChange={(e) => setTopic(e.target.value)}
            className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs text-slate-800"
          />
        </div>
      </div>

      {/* Roster Strip */}
      <div className="flex flex-wrap items-center justify-between gap-4 p-4 bg-emerald-50/70 border border-emerald-200 rounded-2xl text-xs">
        <div className="flex items-center gap-3">
          <div className="w-8 h-8 rounded-lg bg-emerald-100 text-emerald-800 flex items-center justify-center font-bold">
            <Users className="w-4 h-4" />
          </div>
          <div>
            <span className="font-bold text-emerald-950">Student Roster</span>
            <span className="text-emerald-700 block text-[11px]">
              Present: {presentCount} / {roster.length} Students
            </span>
          </div>
        </div>

        <div className="flex items-center gap-6">
          {shortageCount > 0 && (
            <div className="flex items-center gap-1.5 text-amber-800 bg-amber-100 px-3 py-1 rounded-lg font-semibold">
              <AlertTriangle className="w-3.5 h-3.5" />
              <span>{shortageCount} shortage alert(s) below 75%</span>
            </div>
          )}
          <div className="text-right">
            <span className="text-lg font-black text-emerald-800 font-mono">
              {attendancePercentage}%
            </span>
            <span className="block text-[10px] text-emerald-700 font-semibold uppercase">Session Rate</span>
          </div>
        </div>
      </div>

      {/* Student Roster Table */}
      <div className="bg-white rounded-2xl border border-slate-200/80 shadow-xs overflow-hidden">
        <div className="p-4 border-b border-slate-100 bg-slate-50/50 flex items-center justify-between">
          <span className="text-xs font-bold text-slate-800 uppercase tracking-wider flex items-center gap-2">
            <span>Student Attendance Roster</span>
            {existingSessionPublicId && (
              <span className="px-2 py-0.5 rounded-full bg-sky-100 text-sky-800 text-[10px] font-mono font-bold normal-case">
                Loaded Existing Session ({existingSessionStatus || 'SAVED'})
              </span>
            )}
          </span>
          <span className="text-[11px] text-slate-500 font-mono">Click status button to toggle</span>
        </div>

        {loading ? (
          <div className="p-8 text-center text-xs text-slate-500">Loading students...</div>
        ) : roster.length === 0 ? (
          <div className="p-8 text-center text-xs text-slate-500">
            No students are enrolled in this section yet.
          </div>
        ) : (
          <div className="divide-y divide-slate-100">
            {roster.map((student) => (
              <div
                key={student.id}
                className="p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3 hover:bg-slate-50/60 transition-colors"
              >
                <div className="flex items-center gap-3">
                  <span className="font-mono text-xs font-bold px-2 py-0.5 rounded bg-slate-100 text-slate-800">
                    {student.rollNumber}
                  </span>
                  <div>
                    <div className="text-xs font-bold text-slate-900">{student.name}</div>
                    <div className="text-[11px] font-mono text-slate-400">{student.enrolmentNo}</div>
                  </div>
                </div>

                <div className="flex items-center gap-1.5">
                  {(['PRESENT', 'ABSENT', 'LATE', 'ON_DUTY'] as const).map((status) => (
                    <button
                      key={status}
                      type="button"
                      onClick={() => handleStatusChange(student.id, status)}
                      className={`px-3 py-1.5 rounded-xl text-xs font-bold transition-all ${
                        student.status === status
                          ? status === 'PRESENT'
                            ? 'bg-emerald-600 text-white shadow-xs'
                            : status === 'ABSENT'
                            ? 'bg-rose-600 text-white shadow-xs'
                            : status === 'LATE'
                            ? 'bg-amber-500 text-white shadow-xs'
                            : 'bg-sky-600 text-white shadow-xs'
                          : 'bg-slate-100 text-slate-600 hover:bg-slate-200'
                      }`}
                    >
                      {status.replace('_', ' ')}
                    </button>
                  ))}
                </div>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
