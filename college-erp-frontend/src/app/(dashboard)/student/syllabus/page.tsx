'use client';

import React, { useState, useEffect, useCallback } from 'react';
import { BookOpen, Clock, FileText, Download, PlusCircle, CheckCircle2 } from 'lucide-react';
import apiClient from '@/lib/api';
import { getStoredUser } from '@/lib/auth';
import { SyllabusUnit, Course } from '@/lib/types';

interface EnrollmentItem {
  id: number;
  publicId: string;
  courseId: number;
  courseCode: string;
  courseName: string;
  credits: number;
  semesterNumber: number;
  status: string;
}

export default function StudentSyllabusPage() {
  const [courses, setCourses] = useState<Course[]>([]);
  const [enrollments, setEnrollments] = useState<EnrollmentItem[]>([]);
  const [selectedCourseId, setSelectedCourseId] = useState<number | ''>('');
  const [units, setUnits] = useState<SyllabusUnit[]>([]);
  const [loading, setLoading] = useState(true);
  const [enrolling, setEnrolling] = useState(false);
  const [msg, setMsg] = useState<string | null>(null);

  const fetchSyllabus = useCallback(async (courseId: number | '') => {
    if (!courseId) {
      setUnits([]);
      setLoading(false);
      return;
    }
    setLoading(true);
    try {
      const res = await apiClient.get(`/api/v1/syllabus/course/${courseId}`);
      setUnits(Array.isArray(res.data?.data) ? res.data.data : []);
    } catch {
      setUnits([]);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    async function init() {
      const user = getStoredUser();
      const [coursesRes, enrollRes] = await Promise.all([
        apiClient.get('/api/v1/academic/subjects', { params: { size: 100, ...(user?.collegeId ? { collegeId: user.collegeId } : {}) } }).catch(() => null),
        user?.studentId
          ? apiClient.get(`/api/v1/enrollments/student/${user.studentId}`).catch(() => null)
          : Promise.resolve(null),
      ]);

      const allCourses: Course[] = coursesRes?.data?.data?.content || coursesRes?.data?.data || [];
      const studentEnrolls: EnrollmentItem[] = Array.isArray(enrollRes?.data?.data) ? enrollRes.data.data : [];

      setCourses(allCourses);
      setEnrollments(studentEnrolls);

      const defaultCourseId = studentEnrolls[0]?.courseId || allCourses[0]?.id || '';
      setSelectedCourseId(defaultCourseId);
      await fetchSyllabus(defaultCourseId);
    }
    init();
  }, [fetchSyllabus]);

  const isEnrolled = selectedCourseId ? enrollments.some((e) => e.courseId === Number(selectedCourseId)) : false;

  const handleSelfEnroll = async () => {
    const user = getStoredUser();
    if (!user?.studentId || !selectedCourseId) return;
    setEnrolling(true);
    setMsg(null);
    try {
      const res = await apiClient.post('/api/v1/enrollments', {
        studentId: user.studentId,
        courseId: Number(selectedCourseId),
        semesterNumber: user.currentSemester || 1,
      });
      if (res.data?.data) {
        setEnrollments((prev) => [...prev, res.data.data]);
        setMsg('Successfully enrolled in the selected course.');
      }
    } catch (err: any) {
      setMsg(err.response?.data?.message || 'Unable to enroll in course.');
    } finally {
      setEnrolling(false);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <div className="text-xs font-semibold text-sky-600 uppercase tracking-wider">
            Enrolled Course Curriculum
          </div>
          <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight mt-0.5">
            Course Syllabus &amp; Study Materials
          </h1>
          <p className="text-xs text-slate-500 mt-1">
            Select a course to inspect modular chapter outlines, manage enrollments, and download study materials.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <select
            value={selectedCourseId}
            onChange={(e) => {
              const id = e.target.value ? Number(e.target.value) : '';
              setSelectedCourseId(id);
              void fetchSyllabus(id);
            }}
            className="px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs font-semibold text-slate-800"
          >
            <option value="">Select course...</option>
            {courses.map((c) => (
              <option key={c.id} value={c.id}>
                {c.code} — {c.name} {enrollments.some((en) => en.courseId === c.id) ? '(Enrolled)' : ''}
              </option>
            ))}
          </select>

          {selectedCourseId && !isEnrolled && (
            <button
              onClick={handleSelfEnroll}
              disabled={enrolling}
              className="px-3.5 py-2 bg-sky-600 hover:bg-sky-700 disabled:opacity-50 text-white rounded-xl text-xs font-bold flex items-center gap-1.5"
            >
              <PlusCircle className="w-3.5 h-3.5" />
              <span>{enrolling ? 'Enrolling...' : 'Enroll in Course'}</span>
            </button>
          )}
          {selectedCourseId && isEnrolled && (
            <span className="inline-flex items-center gap-1 px-3 py-1.5 rounded-xl bg-emerald-50 text-emerald-700 border border-emerald-200 text-xs font-bold">
              <CheckCircle2 className="w-3.5 h-3.5" />
              <span>Enrolled</span>
            </span>
          )}
        </div>
      </div>

      {msg && (
        <div className="p-3 rounded-xl bg-sky-50 border border-sky-200 text-sky-800 text-xs font-medium">
          {msg}
        </div>
      )}

      {loading ? (
        <div className="p-12 text-center text-slate-400">
          <div className="w-6 h-6 border-2 border-sky-500 border-t-transparent rounded-full animate-spin mx-auto mb-2"></div>
          <span className="text-xs">Loading curriculum...</span>
        </div>
      ) : units.length === 0 ? (
        <div className="p-8 text-center bg-white rounded-2xl border border-slate-200">
          <BookOpen className="w-8 h-8 text-slate-300 mx-auto mb-2" />
          <p className="text-xs text-slate-500">No syllabus units have been published for the selected course yet.</p>
        </div>
      ) : (
        <div className="space-y-4">
          {units.map((unit) => (
            <div
              key={unit.id}
              className="bg-white rounded-2xl border border-slate-200/80 shadow-xs p-5 transition-all hover:shadow-md"
            >
              <div className="flex flex-col sm:flex-row sm:items-start justify-between gap-3">
                <div className="space-y-1">
                  <div className="flex items-center gap-2">
                    <span className="px-2.5 py-0.5 rounded-full text-[10px] font-mono font-bold bg-sky-50 text-sky-800 border border-sky-200">
                      Unit {unit.unitNumber}
                    </span>
                    <h2 className="text-base font-bold text-slate-900">{unit.title}</h2>
                  </div>
                  <p className="text-xs text-slate-600 max-w-3xl leading-relaxed">
                    {unit.description}
                  </p>
                </div>

                <span className="text-xs text-slate-500 font-semibold flex items-center gap-1 bg-slate-50 px-2.5 py-1 rounded-lg border border-slate-100 flex-shrink-0">
                  <Clock className="w-3.5 h-3.5 text-slate-400" />
                  {unit.hoursAllocated} Hours
                </span>
              </div>

              {unit.studyMaterials && unit.studyMaterials.length > 0 && (
                <div className="mt-4 pt-3.5 border-t border-slate-100">
                  <div className="text-[11px] font-bold text-slate-500 uppercase tracking-wider mb-2">
                    Course Resources &amp; Downloads
                  </div>

                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
                    {unit.studyMaterials.map((mat) => (
                      <div
                        key={mat.id}
                        className="p-3 rounded-xl bg-slate-50 border border-slate-200/70 flex items-center justify-between text-xs hover:bg-white transition-colors"
                      >
                        <div className="flex items-center gap-2.5 min-w-0">
                          <FileText className="w-4 h-4 text-sky-600 flex-shrink-0" />
                          <div className="min-w-0">
                            <div className="font-semibold text-slate-800 truncate">{mat.title}</div>
                            <div className="text-[10px] text-slate-400 font-mono">
                              {(mat.fileSizeBytes / (1024 * 1024)).toFixed(1)} MB · {mat.materialType}
                            </div>
                          </div>
                        </div>

                        <a
                          href={mat.fileUrl}
                          target="_blank"
                          rel="noreferrer"
                          className="px-2.5 py-1 rounded-lg bg-sky-50 hover:bg-sky-100 text-sky-800 border border-sky-200 font-semibold flex items-center gap-1 transition-colors flex-shrink-0"
                        >
                          <Download className="w-3.5 h-3.5" />
                          <span>Open</span>
                        </a>
                      </div>
                    ))}
                  </div>
                </div>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
