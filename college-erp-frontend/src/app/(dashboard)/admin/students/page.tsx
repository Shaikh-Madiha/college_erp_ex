'use client';

import React, { useState, useEffect, useCallback } from 'react';
import {
  PlusCircle,
  Search,
  CheckCircle2,
  X,
  AlertCircle,
  Eye,
  Pencil,
  Trash2,
  ChevronLeft,
  ChevronRight,
  RotateCcw,
} from 'lucide-react';
import apiClient from '@/lib/api';
import { useRealtimeRefresh } from '@/lib/realtime';
import { Program, Section, Semester, Student } from '@/lib/types';
import { getStoredUser } from '@/lib/auth';

const EMPTY_FORM = {
  firstName: '',
  lastName: '',
  email: '',
  phoneNumber: '',
  gender: 'MALE',
  programId: '',
  currentSemester: 1,
  semesterId: '',
  sectionId: '',
  status: 'ACTIVE',
};

export default function StudentAdmissionsPage() {
  const [students, setStudents] = useState<Student[]>([]);
  const [programs, setPrograms] = useState<Program[]>([]);
  const [semesters, setSemesters] = useState<Semester[]>([]);
  const [sections, setSections] = useState<Section[]>([]);
  const [loading, setLoading] = useState(true);

  // Server-side search, filter & pagination state
  const [searchInput, setSearchInput] = useState('');
  const [searchQuery, setSearchQuery] = useState('');
  const [filterProgramId, setFilterProgramId] = useState('');
  const [filterSemester, setFilterSemester] = useState('');
  const [filterStatus, setFilterStatus] = useState('');
  const [page, setPage] = useState(0);
  const [size, setSize] = useState(10);
  const [totalElements, setTotalElements] = useState(0);
  const [totalPages, setTotalPages] = useState(0);

  // Modals & action state
  const [modalOpen, setModalOpen] = useState(false);
  const [editingStudent, setEditingStudent] = useState<Student | null>(null);
  const [viewingStudent, setViewingStudent] = useState<Student | null>(null);
  const [form, setForm] = useState(EMPTY_FORM);
  const [submitting, setSubmitting] = useState(false);
  const [deletingPublicId, setDeletingPublicId] = useState<string | null>(null);
  const [msg, setMsg] = useState<{ type: 'success' | 'error'; text: string } | null>(null);
  const [pageFeedback, setPageFeedback] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  // Debounce search input
  useEffect(() => {
    const timer = setTimeout(() => {
      setSearchQuery(searchInput.trim());
      setPage(0);
    }, 300);
    return () => clearTimeout(timer);
  }, [searchInput]);

  const fetchStudents = useCallback(async () => {
    setLoading(true);
    try {
      const user = getStoredUser();
      const params: Record<string, any> = {
        page,
        size,
        sortBy: 'firstName',
        sortDirection: 'ASC',
      };
      if (user?.collegeId) params.collegeId = user.collegeId;
      if (searchQuery) params.search = searchQuery;
      if (filterProgramId) params.programId = Number(filterProgramId);
      if (filterSemester) params.semester = Number(filterSemester);
      if (filterStatus) params.status = filterStatus;

      const res = await apiClient.get('/api/v1/students', { params });
      const paged = res.data?.data;
      if (paged && Array.isArray(paged.content)) {
        setStudents(paged.content);
        setTotalElements(Number(paged.totalElements ?? paged.content.length));
        setTotalPages(Number(paged.totalPages ?? 1));
      } else if (Array.isArray(paged)) {
        setStudents(paged);
        setTotalElements(paged.length);
        setTotalPages(1);
      } else {
        setStudents([]);
        setTotalElements(0);
        setTotalPages(0);
      }
    } catch {
      setStudents([]);
      setTotalElements(0);
      setTotalPages(0);
    } finally {
      setLoading(false);
    }
  }, [page, size, searchQuery, filterProgramId, filterSemester, filterStatus]);

  useEffect(() => {
    void fetchStudents();
  }, [fetchStudents]);

  useRealtimeRefresh(['STUDENT', 'USER', 'DEPARTMENT'], () => {
    void fetchStudents();
  });

  useEffect(() => {
    const user = getStoredUser();
    apiClient
      .get('/api/v1/programs', { params: { page: 0, size: 100, ...(user?.collegeId ? { collegeId: user.collegeId } : {}) } })
      .then((res) => setPrograms(res.data?.data?.content || []))
      .catch(() => setPrograms([]));
  }, []);

  useEffect(() => {
    setSemesters([]);
    setSections([]);
    if (!form.programId) return;
    apiClient
      .get('/api/v1/semesters', { params: { programId: form.programId, page: 0, size: 100 } })
      .then((res) => {
        const list: Semester[] = res.data?.data?.content || [];
        setSemesters(list);
        if (editingStudent && !form.semesterId) {
          const matched = list.find((s) => s.semesterNumber === editingStudent.currentSemester);
          if (matched) {
            setForm((prev) => ({ ...prev, semesterId: String(matched.id) }));
          }
        }
      })
      .catch(() => setSemesters([]));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [form.programId]);

  useEffect(() => {
    setSections([]);
    if (!form.semesterId) return;
    apiClient
      .get('/api/v1/sections', { params: { semesterId: form.semesterId, page: 0, size: 100 } })
      .then((res) => setSections(res.data?.data?.content || []))
      .catch(() => setSections([]));
  }, [form.semesterId]);

  const openCreateModal = () => {
    setEditingStudent(null);
    setForm(EMPTY_FORM);
    setMsg(null);
    setModalOpen(true);
  };

  const openEditModal = (student: Student) => {
    setEditingStudent(student);
    setForm({
      firstName: student.firstName || '',
      lastName: student.lastName || '',
      email: student.email || '',
      phoneNumber: student.phoneNumber || '',
      gender: student.gender || 'MALE',
      programId: student.programId ? String(student.programId) : '',
      currentSemester: student.currentSemester || 1,
      semesterId: '',
      sectionId: student.sectionId ? String(student.sectionId) : '',
      status: student.status || 'ACTIVE',
    });
    setMsg(null);
    setModalOpen(true);
  };

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    setMsg(null);

    try {
      const selectedSemester = semesters.find((semester) => String(semester.id) === form.semesterId);
      const payload = {
        programId: Number(form.programId),
        currentSemester: selectedSemester?.semesterNumber || form.currentSemester,
        sectionId: form.sectionId ? Number(form.sectionId) : undefined,
        academicYearId: selectedSemester?.academicYearId || editingStudent?.academicYearId,
        firstName: form.firstName.trim(),
        lastName: form.lastName.trim(),
        email: form.email.trim(),
        phoneNumber: form.phoneNumber.trim(),
        gender: form.gender,
        status: form.status,
        ...(editingStudent ? {} : { admissionDate: new Date().toISOString().split('T')[0] }),
      };

      const res = editingStudent
        ? await apiClient.put(`/api/v1/students/${editingStudent.publicId}`, payload)
        : await apiClient.post('/api/v1/students', payload);

      if (!res.data?.success || !res.data?.data) {
        throw new Error(res.data?.message || 'Student save failed');
      }

      setMsg({
        type: 'success',
        text: editingStudent
          ? `Student ${form.firstName} updated successfully!`
          : `Student ${form.firstName} admitted successfully!`,
      });
      setTimeout(() => {
        setModalOpen(false);
        setEditingStudent(null);
        void fetchStudents();
      }, 700);
    } catch (err: any) {
      setMsg({ type: 'error', text: err.response?.data?.message || err.message || 'Failed to save student' });
    } finally {
      setSubmitting(false);
    }
  };

  const handleDelete = async (student: Student) => {
    const confirmed = window.confirm(
      `Remove student "${student.firstName} ${student.lastName || ''}" (${student.enrolmentNo}) from the directory?`
    );
    if (!confirmed) return;

    setDeletingPublicId(student.publicId);
    setPageFeedback(null);
    try {
      await apiClient.delete(`/api/v1/students/${student.publicId}`);
      setPageFeedback({ type: 'success', text: `Student ${student.enrolmentNo} deleted.` });
      void fetchStudents();
    } catch (err: any) {
      setPageFeedback({
        type: 'error',
        text: err.response?.data?.message || 'Failed to delete student.',
      });
    } finally {
      setDeletingPublicId(null);
    }
  };

  const resetFilters = () => {
    setSearchInput('');
    setSearchQuery('');
    setFilterProgramId('');
    setFilterSemester('');
    setFilterStatus('');
    setPage(0);
  };

  const hasActiveFilters = Boolean(searchInput || filterProgramId || filterSemester || filterStatus);
  const startRow = totalElements === 0 ? 0 : page * size + 1;
  const endRow = Math.min((page + 1) * size, totalElements);

  const statusBadgeClass = (status: string) => {
    switch ((status || '').toUpperCase()) {
      case 'ACTIVE':
        return 'bg-emerald-50 text-emerald-700 border-emerald-200';
      case 'GRADUATED':
        return 'bg-sky-50 text-sky-700 border-sky-200';
      case 'SUSPENDED':
      case 'INACTIVE':
        return 'bg-rose-50 text-rose-700 border-rose-200';
      default:
        return 'bg-slate-100 text-slate-700 border-slate-200';
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
        <div>
          <div className="text-xs font-semibold text-sky-600 uppercase tracking-wider">
            Learner Community
          </div>
          <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight mt-0.5">
            Student Admissions &amp; Directory
          </h1>
          <p className="text-xs text-slate-500 mt-1">
            Enroll students, generate official university enrolment IDs, and manage section cohort allocations.
          </p>
        </div>

        <button
          onClick={openCreateModal}
          className="px-4 py-2 bg-sky-600 hover:bg-sky-700 text-white rounded-xl text-xs font-bold shadow-sm shadow-sky-600/20 flex items-center gap-1.5 transition-all"
        >
          <PlusCircle className="w-4 h-4" />
          <span>Admit New Student</span>
        </button>
      </div>

      {pageFeedback && (
        <div
          className={`p-3 rounded-xl text-xs flex items-center justify-between border ${
            pageFeedback.type === 'success'
              ? 'bg-emerald-50 text-emerald-800 border-emerald-200'
              : 'bg-rose-50 text-rose-800 border-rose-200'
          }`}
        >
          <div className="flex items-center gap-2">
            {pageFeedback.type === 'success' ? (
              <CheckCircle2 className="w-4 h-4 text-emerald-600" />
            ) : (
              <AlertCircle className="w-4 h-4 text-rose-600" />
            )}
            <span>{pageFeedback.text}</span>
          </div>
          <button onClick={() => setPageFeedback(null)} className="text-current opacity-70 hover:opacity-100">
            <X className="w-3.5 h-3.5" />
          </button>
        </div>
      )}

      {/* Server-side Filter & Search Bar */}
      <div className="bg-white rounded-2xl border border-slate-200/80 shadow-xs p-4 grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-3">
        <div className="lg:col-span-2 relative">
          <Search className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            value={searchInput}
            onChange={(e) => setSearchInput(e.target.value)}
            placeholder="Search by enrolment no, name, or email..."
            className="w-full pl-9 pr-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs text-slate-800 focus:outline-none focus:ring-2 focus:ring-sky-500/30"
          />
        </div>

        <select
          value={filterProgramId}
          onChange={(e) => {
            setFilterProgramId(e.target.value);
            setPage(0);
          }}
          className="px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs text-slate-800"
        >
          <option value="">All Programs</option>
          {programs.map((program) => (
            <option key={program.id} value={program.id}>
              {program.code} · {program.name}
            </option>
          ))}
        </select>

        <div className="flex gap-2">
          <select
            value={filterSemester}
            onChange={(e) => {
              setFilterSemester(e.target.value);
              setPage(0);
            }}
            className="w-1/2 px-2.5 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs text-slate-800"
          >
            <option value="">All Sem</option>
            {[1, 2, 3, 4, 5, 6, 7, 8].map((sem) => (
              <option key={sem} value={sem}>
                Sem {sem}
              </option>
            ))}
          </select>

          <select
            value={filterStatus}
            onChange={(e) => {
              setFilterStatus(e.target.value);
              setPage(0);
            }}
            className="w-1/2 px-2.5 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs text-slate-800"
          >
            <option value="">All Status</option>
            <option value="ACTIVE">ACTIVE</option>
            <option value="INACTIVE">INACTIVE</option>
            <option value="GRADUATED">GRADUATED</option>
            <option value="SUSPENDED">SUSPENDED</option>
          </select>
        </div>

        <div className="flex items-center justify-end gap-2">
          {hasActiveFilters && (
            <button
              type="button"
              onClick={resetFilters}
              className="px-3 py-2 rounded-xl border border-slate-200 text-xs font-semibold text-slate-600 hover:bg-slate-50 flex items-center gap-1"
            >
              <RotateCcw className="w-3.5 h-3.5" />
              <span>Reset</span>
            </button>
          )}
          <select
            value={size}
            onChange={(e) => {
              setSize(Number(e.target.value));
              setPage(0);
            }}
            className="px-2.5 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs text-slate-700"
          >
            <option value={10}>10 / page</option>
            <option value={20}>20 / page</option>
            <option value={50}>50 / page</option>
          </select>
        </div>
      </div>

      {/* Directory Table */}
      <div className="bg-white rounded-2xl border border-slate-200/80 shadow-xs overflow-hidden">
        <div className="overflow-x-auto">
          <table className="w-full text-left border-collapse">
            <thead>
              <tr className="bg-slate-50/80 border-b border-slate-200/80 text-[11px] font-bold uppercase tracking-wider text-slate-500">
                <th className="py-3 px-4">Student Identity</th>
                <th className="py-3 px-4">Roll &amp; Cohort</th>
                <th className="py-3 px-4">Contact Details</th>
                <th className="py-3 px-4">Admission Date</th>
                <th className="py-3 px-4">Status</th>
                <th className="py-3 px-4 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 text-xs">
              {loading ? (
                <tr>
                  <td colSpan={6} className="py-10 text-center text-slate-500">
                    Loading students from server...
                  </td>
                </tr>
              ) : students.length === 0 ? (
                <tr>
                  <td colSpan={6} className="py-10 text-center text-slate-500">
                    No students matched the current filters.
                  </td>
                </tr>
              ) : (
                students.map((row) => (
                  <tr key={row.publicId || row.id} className="hover:bg-slate-50/70 transition-colors">
                    <td className="py-3 px-4">
                      <div className="flex items-center gap-2.5">
                        <div className="w-9 h-9 rounded-xl bg-sky-50 text-sky-700 flex items-center justify-center font-bold text-xs flex-shrink-0">
                          {row.firstName?.[0] || 'S'}
                        </div>
                        <div>
                          <div className="font-bold text-slate-900">
                            {row.firstName} {row.lastName}
                          </div>
                          <div className="text-[11px] font-mono text-sky-700 font-semibold">{row.enrolmentNo}</div>
                        </div>
                      </div>
                    </td>
                    <td className="py-3 px-4">
                      <span className="font-mono text-xs font-bold px-2 py-0.5 rounded bg-slate-100 text-slate-800">
                        {row.rollNumber || '—'}
                      </span>
                      <div className="text-[11px] text-slate-500 mt-1">
                        {row.programName || '—'} · Sem {row.currentSemester} ({row.sectionName || '—'})
                      </div>
                    </td>
                    <td className="py-3 px-4">
                      <div className="text-xs font-mono text-slate-700">{row.email}</div>
                      <div className={`mt-1 text-[10px] font-semibold ${row.userId ? 'text-emerald-700' : 'text-amber-700'}`}>
                        {row.userId ? 'Login account linked' : 'No login account linked'}
                      </div>
                      <div className="text-[11px] text-slate-400 font-mono">{row.phoneNumber || '—'}</div>
                    </td>
                    <td className="py-3 px-4 font-mono text-[11px] text-slate-500">
                      {row.admissionDate || '—'}
                    </td>
                    <td className="py-3 px-4">
                      <span
                        className={`inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-[10px] font-bold border ${statusBadgeClass(
                          row.status
                        )}`}
                      >
                        <span className="w-1.5 h-1.5 rounded-full bg-current"></span>
                        {row.status}
                      </span>
                    </td>
                    <td className="py-3 px-4">
                      <div className="flex items-center justify-end gap-1.5">
                        <button
                          type="button"
                          title="View student"
                          onClick={() => setViewingStudent(row)}
                          className="p-1.5 rounded-lg border border-slate-200 text-slate-600 hover:bg-sky-50 hover:text-sky-700 transition-colors"
                        >
                          <Eye className="w-3.5 h-3.5" />
                        </button>
                        <button
                          type="button"
                          title="Edit student"
                          onClick={() => openEditModal(row)}
                          className="p-1.5 rounded-lg border border-slate-200 text-slate-600 hover:bg-amber-50 hover:text-amber-700 transition-colors"
                        >
                          <Pencil className="w-3.5 h-3.5" />
                        </button>
                        <button
                          type="button"
                          title="Delete student"
                          disabled={deletingPublicId === row.publicId}
                          onClick={() => void handleDelete(row)}
                          className="p-1.5 rounded-lg border border-slate-200 text-slate-600 hover:bg-rose-50 hover:text-rose-700 disabled:opacity-50 transition-colors"
                        >
                          <Trash2 className="w-3.5 h-3.5" />
                        </button>
                      </div>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>

        {/* Pagination Footer */}
        <div className="px-4 py-3 border-t border-slate-100 bg-slate-50/60 flex flex-col sm:flex-row items-center justify-between gap-2 text-xs text-slate-600">
          <div>
            Showing <span className="font-bold text-slate-900">{startRow}</span>–
            <span className="font-bold text-slate-900">{endRow}</span> of{' '}
            <span className="font-bold text-slate-900">{totalElements}</span> students
          </div>

          <div className="flex items-center gap-2">
            <button
              type="button"
              disabled={page <= 0 || loading}
              onClick={() => setPage((p) => Math.max(0, p - 1))}
              className="px-2.5 py-1.5 rounded-lg border border-slate-200 bg-white hover:bg-slate-50 disabled:opacity-40 font-semibold flex items-center gap-1"
            >
              <ChevronLeft className="w-3.5 h-3.5" />
              <span>Prev</span>
            </button>
            <span className="font-mono text-[11px] px-2">
              Page {totalPages === 0 ? 0 : page + 1} / {totalPages}
            </span>
            <button
              type="button"
              disabled={loading || page + 1 >= totalPages}
              onClick={() => setPage((p) => p + 1)}
              className="px-2.5 py-1.5 rounded-lg border border-slate-200 bg-white hover:bg-slate-50 disabled:opacity-40 font-semibold flex items-center gap-1"
            >
              <span>Next</span>
              <ChevronRight className="w-3.5 h-3.5" />
            </button>
          </div>
        </div>
      </div>

      {/* View Modal */}
      {viewingStudent && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/60 backdrop-blur-xs">
          <div className="w-full max-w-md bg-white rounded-2xl shadow-2xl border border-slate-200 overflow-hidden">
            <div className="p-4 border-b border-slate-100 flex items-center justify-between bg-slate-50">
              <h3 className="text-sm font-bold text-slate-900">Student Profile</h3>
              <button onClick={() => setViewingStudent(null)} className="text-slate-400 hover:text-slate-600">
                <X className="w-4 h-4" />
              </button>
            </div>
            <div className="p-5 space-y-3 text-xs">
              <div>
                <div className="text-base font-extrabold text-slate-900">
                  {viewingStudent.firstName} {viewingStudent.lastName}
                </div>
                <div className="font-mono text-sky-700 font-bold">{viewingStudent.enrolmentNo}</div>
              </div>
              <div className="grid grid-cols-2 gap-3 pt-2 border-t border-slate-100">
                <div>
                  <span className="text-[10px] uppercase font-bold text-slate-400 block">Email</span>
                  <span className="font-mono text-slate-800">{viewingStudent.email}</span>
                </div>
                <div>
                  <span className="text-[10px] uppercase font-bold text-slate-400 block">Phone</span>
                  <span className="font-mono text-slate-800">{viewingStudent.phoneNumber || '—'}</span>
                </div>
                <div>
                  <span className="text-[10px] uppercase font-bold text-slate-400 block">Program</span>
                  <span className="font-semibold text-slate-800">{viewingStudent.programName || '—'}</span>
                </div>
                <div>
                  <span className="text-[10px] uppercase font-bold text-slate-400 block">Semester / Section</span>
                  <span className="font-semibold text-slate-800">
                    Sem {viewingStudent.currentSemester} ({viewingStudent.sectionName || '—'})
                  </span>
                </div>
                <div>
                  <span className="text-[10px] uppercase font-bold text-slate-400 block">Roll Number</span>
                  <span className="font-mono text-slate-800">{viewingStudent.rollNumber || '—'}</span>
                </div>
                <div>
                  <span className="text-[10px] uppercase font-bold text-slate-400 block">Status</span>
                  <span className="font-bold text-slate-800">{viewingStudent.status}</span>
                </div>
                <div>
                  <span className="text-[10px] uppercase font-bold text-slate-400 block">Gender</span>
                  <span className="text-slate-800">{viewingStudent.gender || '—'}</span>
                </div>
                <div>
                  <span className="text-[10px] uppercase font-bold text-slate-400 block">Admission Date</span>
                  <span className="font-mono text-slate-800">{viewingStudent.admissionDate || '—'}</span>
                </div>
              </div>
              <div className="pt-3 flex justify-end gap-2 border-t border-slate-100">
                <button
                  type="button"
                  onClick={() => {
                    const target = viewingStudent;
                    setViewingStudent(null);
                    openEditModal(target);
                  }}
                  className="px-3.5 py-2 rounded-xl bg-amber-50 hover:bg-amber-100 text-amber-800 font-bold"
                >
                  Edit Student
                </button>
                <button
                  type="button"
                  onClick={() => setViewingStudent(null)}
                  className="px-3.5 py-2 rounded-xl bg-slate-900 hover:bg-slate-800 text-white font-bold"
                >
                  Close
                </button>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* Create / Edit Modal */}
      {modalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/60 backdrop-blur-xs">
          <div className="w-full max-w-md bg-white rounded-2xl shadow-2xl border border-slate-200 overflow-hidden animate-in fade-in zoom-in-95">
            <div className="p-4 border-b border-slate-100 flex items-center justify-between bg-slate-50">
              <h3 className="text-sm font-bold text-slate-900">
                {editingStudent ? `Edit Student (${editingStudent.enrolmentNo})` : 'Admit New Student'}
              </h3>
              <button
                onClick={() => {
                  setModalOpen(false);
                  setEditingStudent(null);
                }}
                className="text-slate-400 hover:text-slate-600"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <form onSubmit={handleSave} className="p-5 space-y-3.5">
              {msg && (
                <div
                  className={`p-2.5 rounded-xl text-xs flex items-center gap-2 ${
                    msg.type === 'success' ? 'bg-emerald-50 text-emerald-800' : 'bg-rose-50 text-rose-800'
                  }`}
                >
                  {msg.type === 'success' ? <CheckCircle2 className="w-4 h-4" /> : <AlertCircle className="w-4 h-4" />}
                  <span>{msg.text}</span>
                </div>
              )}

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">First Name</label>
                  <input
                    type="text"
                    required
                    value={form.firstName}
                    onChange={(e) => setForm({ ...form, firstName: e.target.value })}
                    placeholder="Aditya"
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Last Name</label>
                  <input
                    type="text"
                    value={form.lastName}
                    onChange={(e) => setForm({ ...form, lastName: e.target.value })}
                    placeholder="Gupta"
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                  />
                </div>
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Email</label>
                  <input
                    type="email"
                    required
                    value={form.email}
                    onChange={(e) => setForm({ ...form, email: e.target.value })}
                    placeholder="aditya.gupta@college.erp"
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800 font-mono"
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Phone Number</label>
                  <input
                    type="tel"
                    value={form.phoneNumber}
                    onChange={(e) => setForm({ ...form, phoneNumber: e.target.value })}
                    placeholder="+91-9876543210"
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800 font-mono"
                  />
                </div>
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Program</label>
                <select
                  required
                  value={form.programId}
                  onChange={(e) => setForm({ ...form, programId: e.target.value, semesterId: '', sectionId: '' })}
                  className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                >
                  <option value="">Select a program</option>
                  {programs.map((program) => (
                    <option key={program.id} value={program.id}>
                      {program.code} · {program.name}
                    </option>
                  ))}
                </select>
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Semester</label>
                  <select
                    required={!editingStudent}
                    value={form.semesterId}
                    onChange={(e) => {
                      const semester = semesters.find((item) => String(item.id) === e.target.value);
                      setForm({
                        ...form,
                        semesterId: e.target.value,
                        currentSemester: semester?.semesterNumber || 1,
                        sectionId: '',
                      });
                    }}
                    disabled={!form.programId}
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                  >
                    <option value="">Select semester</option>
                    {semesters.map((semester) => (
                      <option key={semester.id} value={semester.id}>
                        Semester {semester.semesterNumber}
                      </option>
                    ))}
                  </select>
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Section</label>
                  <select
                    required={!editingStudent}
                    value={form.sectionId}
                    onChange={(e) => setForm({ ...form, sectionId: e.target.value })}
                    disabled={!form.semesterId}
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                  >
                    <option value="">Select section</option>
                    {sections.map((section) => (
                      <option key={section.id} value={section.id}>
                        {section.name}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Gender</label>
                  <select
                    value={form.gender}
                    onChange={(e) => setForm({ ...form, gender: e.target.value })}
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                  >
                    <option value="MALE">Male</option>
                    <option value="FEMALE">Female</option>
                    <option value="OTHER">Other</option>
                  </select>
                </div>
                {editingStudent && (
                  <div>
                    <label className="block text-xs font-semibold text-slate-700 mb-1">Status</label>
                    <select
                      value={form.status}
                      onChange={(e) => setForm({ ...form, status: e.target.value })}
                      className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                    >
                      <option value="ACTIVE">ACTIVE</option>
                      <option value="INACTIVE">INACTIVE</option>
                      <option value="GRADUATED">GRADUATED</option>
                      <option value="SUSPENDED">SUSPENDED</option>
                    </select>
                  </div>
                )}
              </div>

              <div className="pt-2 flex justify-end gap-2 border-t border-slate-100">
                <button
                  type="button"
                  onClick={() => {
                    setModalOpen(false);
                    setEditingStudent(null);
                  }}
                  className="px-4 py-2 rounded-xl text-xs font-semibold text-slate-600 hover:bg-slate-100"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={submitting}
                  className="px-4 py-2 bg-sky-600 hover:bg-sky-700 text-white rounded-xl text-xs font-bold"
                >
                  {submitting ? 'Saving...' : editingStudent ? 'Save Changes' : 'Admit Student'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
