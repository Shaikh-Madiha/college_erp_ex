'use client';

import React, { useState, useEffect, useCallback } from 'react';
import {
  BookOpen,
  PlusCircle,
  FileText,
  Clock,
  Download,
  CheckCircle2,
  X,
  AlertCircle,
} from 'lucide-react';
import apiClient from '@/lib/api';
import { getStoredUser } from '@/lib/auth';
import { SyllabusUnit, Course } from '@/lib/types';

export default function FacultySyllabusPage() {
  const [courses, setCourses] = useState<Course[]>([]);
  const [selectedCourseId, setSelectedCourseId] = useState<number | ''>('');
  const [units, setUnits] = useState<SyllabusUnit[]>([]);
  const [loading, setLoading] = useState(true);

  // Modals
  const [unitModalOpen, setUnitModalOpen] = useState(false);
  const [materialModalOpen, setMaterialModalOpen] = useState(false);
  const [selectedUnitId, setSelectedUnitId] = useState<number | null>(null);

  // Unit form
  const [unitForm, setUnitForm] = useState({
    unitNumber: 1,
    title: '',
    description: '',
    hoursAllocated: 12,
  });

  // Material form
  const [materialForm, setMaterialForm] = useState({
    title: '',
    materialType: 'DOCUMENT',
    fileUrl: '',
  });

  const [submitting, setSubmitting] = useState(false);
  const [msg, setMsg] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  const fetchSyllabus = useCallback(async (courseId: number | '') => {
    if (!courseId) {
      setUnits([]);
      setLoading(false);
      return;
    }
    setLoading(true);
    try {
      const res = await apiClient.get(`/api/v1/syllabus/course/${courseId}`);
      if (res.data?.data && Array.isArray(res.data.data)) {
        setUnits(res.data.data);
      } else {
        setUnits([]);
      }
    } catch (err) {
      console.error(err);
      setUnits([]);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    async function init() {
      const user = getStoredUser();
      const [coursesRes, allocRes] = await Promise.all([
        apiClient.get('/api/v1/academic/subjects', { params: { size: 100, ...(user?.collegeId ? { collegeId: user.collegeId } : {}) } }).catch(() => null),
        user?.facultyId
          ? apiClient.get(`/api/v1/academic/subjects/allocations/faculty/${user.facultyId}`).catch(() => null)
          : Promise.resolve(null),
      ]);
      const allCourses: Course[] = coursesRes?.data?.data?.content || coursesRes?.data?.data || [];
      const allocs = allocRes?.data?.data || [];
      setCourses(allCourses);
      const defaultId = allocs[0]?.courseId || allCourses[0]?.id || '';
      setSelectedCourseId(defaultId);
      await fetchSyllabus(defaultId);
    }
    init();
  }, [fetchSyllabus]);

  const selectedCourse = courses.find((c) => c.id === Number(selectedCourseId));

  const handleCreateUnit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedCourseId) return;
    setSubmitting(true);
    setMsg(null);

    try {
      await apiClient.post('/api/v1/syllabus/units', {
        courseId: Number(selectedCourseId),
        unitNumber: Number(unitForm.unitNumber),
        title: unitForm.title.trim(),
        description: unitForm.description.trim(),
        hoursAllocated: Number(unitForm.hoursAllocated),
      });

      setMsg({ type: 'success', text: `Unit ${unitForm.unitNumber} created successfully!` });
      setTimeout(() => {
        setUnitModalOpen(false);
        void fetchSyllabus(selectedCourseId);
        setUnitForm({ unitNumber: units.length + 2, title: '', description: '', hoursAllocated: 12 });
      }, 600);
    } catch (err: any) {
      setMsg({ type: 'error', text: err.response?.data?.message || err.message || 'Failed to create unit' });
    } finally {
      setSubmitting(false);
    }
  };

  const handleUploadMaterial = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedUnitId) return;
    setSubmitting(true);
    setMsg(null);

    try {
      const user = getStoredUser();
      await apiClient.post('/api/v1/syllabus/materials', {
        unitId: selectedUnitId,
        title: materialForm.title.trim(),
        materialType: materialForm.materialType,
        fileUrl: materialForm.fileUrl || '/documents/notes.pdf',
        fileSizeBytes: 2048576,
        uploadedByFacultyId: user?.facultyId,
      });

      setMsg({ type: 'success', text: 'Study material uploaded and attached successfully!' });
      setTimeout(() => {
        setMaterialModalOpen(false);
        void fetchSyllabus(selectedCourseId);
        setMaterialForm({ title: '', materialType: 'DOCUMENT', fileUrl: '' });
      }, 600);
    } catch (err: any) {
      setMsg({ type: 'error', text: err.response?.data?.message || err.message || 'Failed to upload material' });
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
        <div>
          <div className="text-xs font-semibold text-amber-600 uppercase tracking-wider">
            Curriculum Authoring
          </div>
          <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight mt-0.5">
            {selectedCourse ? `${selectedCourse.code}: ${selectedCourse.name} Syllabus` : 'Course Syllabus Authoring'}
          </h1>
          <p className="text-xs text-slate-500 mt-1">
            Author modular curriculum units, establish learning hours, and distribute lecture notes and PDFs.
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
                {c.code} — {c.name}
              </option>
            ))}
          </select>

          <button
            onClick={() => {
              setUnitForm({ unitNumber: units.length + 1, title: '', description: '', hoursAllocated: 12 });
              setUnitModalOpen(true);
              setMsg(null);
            }}
            disabled={!selectedCourseId}
            className="px-4 py-2 bg-amber-600 hover:bg-amber-700 disabled:opacity-50 text-white rounded-xl text-xs font-bold shadow-sm shadow-amber-600/20 flex items-center gap-1.5 transition-all"
          >
            <PlusCircle className="w-4 h-4" />
            <span>Add Syllabus Unit</span>
          </button>
        </div>
      </div>

      {loading ? (
        <div className="p-12 text-center text-slate-400">
          <div className="w-6 h-6 border-2 border-amber-500 border-t-transparent rounded-full animate-spin mx-auto mb-2"></div>
          <span className="text-xs">Loading curriculum...</span>
        </div>
      ) : units.length === 0 ? (
        <div className="p-8 text-center bg-white rounded-2xl border border-slate-200">
          <BookOpen className="w-8 h-8 text-slate-300 mx-auto mb-2" />
          <p className="text-xs text-slate-500">No syllabus units created for the selected course yet.</p>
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
                    <span className="px-2.5 py-0.5 rounded-full text-[10px] font-mono font-bold bg-amber-50 text-amber-800 border border-amber-200">
                      Unit {unit.unitNumber}
                    </span>
                    <h2 className="text-base font-bold text-slate-900">{unit.title}</h2>
                  </div>
                  <p className="text-xs text-slate-600 max-w-3xl leading-relaxed">
                    {unit.description}
                  </p>
                </div>

                <div className="flex items-center gap-2">
                  <span className="text-xs text-slate-500 font-semibold flex items-center gap-1 bg-slate-50 px-2.5 py-1 rounded-lg border border-slate-100">
                    <Clock className="w-3.5 h-3.5 text-slate-400" />
                    {unit.hoursAllocated} Hours
                  </span>
                  <button
                    onClick={() => {
                      setSelectedUnitId(unit.id);
                      setMaterialModalOpen(true);
                      setMsg(null);
                    }}
                    className="px-3 py-1 bg-amber-50 hover:bg-amber-100 text-amber-800 border border-amber-200 rounded-lg text-xs font-semibold flex items-center gap-1 transition-colors"
                  >
                    <PlusCircle className="w-3.5 h-3.5" />
                    <span>Attach Material</span>
                  </button>
                </div>
              </div>

              {/* Attached Study Materials */}
              <div className="mt-4 pt-3.5 border-t border-slate-100">
                <div className="text-[11px] font-bold text-slate-500 uppercase tracking-wider mb-2">
                  Learning Resources & Lecture Notes
                </div>

                {unit.studyMaterials && unit.studyMaterials.length > 0 ? (
                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
                    {unit.studyMaterials.map((mat) => (
                      <div
                        key={mat.id}
                        className="p-2.5 rounded-xl bg-slate-50 border border-slate-200/70 flex items-center justify-between text-xs hover:bg-white transition-colors"
                      >
                        <div className="flex items-center gap-2 min-w-0">
                          <FileText className="w-4 h-4 text-amber-600 flex-shrink-0" />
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
                          className="p-1.5 rounded-lg text-slate-500 hover:text-amber-700 hover:bg-amber-50 transition-colors"
                          title="Download Resource"
                        >
                          <Download className="w-4 h-4" />
                        </a>
                      </div>
                    ))}
                  </div>
                ) : (
                  <p className="text-[11px] text-slate-400 italic">No files attached to this unit yet.</p>
                )}
              </div>
            </div>
          ))}
        </div>
      )}

      {/* Add Unit Modal */}
      {unitModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/60 backdrop-blur-xs">
          <div className="w-full max-w-md bg-white rounded-2xl shadow-2xl border border-slate-200 overflow-hidden animate-in fade-in zoom-in-95">
            <div className="p-4 border-b border-slate-100 flex items-center justify-between bg-slate-50">
              <h3 className="text-sm font-bold text-slate-900">Add Syllabus Unit</h3>
              <button onClick={() => setUnitModalOpen(false)} className="text-slate-400 hover:text-slate-600">
                <X className="w-4 h-4" />
              </button>
            </div>

            <form onSubmit={handleCreateUnit} className="p-5 space-y-3.5">
              {msg && (
                <div className={`p-2.5 rounded-xl text-xs flex items-center gap-2 ${msg.type === 'success' ? 'bg-emerald-50 text-emerald-800' : 'bg-rose-50 text-rose-800'}`}>
                  {msg.type === 'success' ? <CheckCircle2 className="w-4 h-4" /> : <AlertCircle className="w-4 h-4" />}
                  <span>{msg.text}</span>
                </div>
              )}

              <div className="grid grid-cols-3 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Unit Number</label>
                  <input
                    type="number"
                    required
                    value={unitForm.unitNumber}
                    onChange={(e) => setUnitForm({ ...unitForm, unitNumber: Number(e.target.value) })}
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                  />
                </div>
                <div className="col-span-2">
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Hours Allocated</label>
                  <input
                    type="number"
                    required
                    value={unitForm.hoursAllocated}
                    onChange={(e) => setUnitForm({ ...unitForm, hoursAllocated: Number(e.target.value) })}
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                  />
                </div>
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Unit Title</label>
                <input
                  type="text"
                  required
                  placeholder="e.g. Unit 3: Graph Algorithms & Minimum Spanning Trees"
                  value={unitForm.title}
                  onChange={(e) => setUnitForm({ ...unitForm, title: e.target.value })}
                  className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Description & Topics</label>
                <textarea
                  rows={3}
                  required
                  placeholder="Graphs, BFS/DFS, Dijkstra, Bellman-Ford, Kruskal and Prim algorithms..."
                  value={unitForm.description}
                  onChange={(e) => setUnitForm({ ...unitForm, description: e.target.value })}
                  className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                />
              </div>

              <div className="pt-2 flex justify-end gap-2 border-t border-slate-100">
                <button type="button" onClick={() => setUnitModalOpen(false)} className="px-4 py-2 rounded-xl text-xs font-semibold text-slate-600 hover:bg-slate-100">
                  Cancel
                </button>
                <button type="submit" disabled={submitting} className="px-4 py-2 bg-amber-600 hover:bg-amber-700 text-white rounded-xl text-xs font-bold">
                  {submitting ? 'Creating...' : 'Create Unit'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Attach Material Modal */}
      {materialModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/60 backdrop-blur-xs">
          <div className="w-full max-w-md bg-white rounded-2xl shadow-2xl border border-slate-200 overflow-hidden animate-in fade-in zoom-in-95">
            <div className="p-4 border-b border-slate-100 flex items-center justify-between bg-slate-50">
              <h3 className="text-sm font-bold text-slate-900">Attach Study Material / Lecture Notes</h3>
              <button onClick={() => setMaterialModalOpen(false)} className="text-slate-400 hover:text-slate-600">
                <X className="w-4 h-4" />
              </button>
            </div>

            <form onSubmit={handleUploadMaterial} className="p-5 space-y-3.5">
              {msg && (
                <div className={`p-2.5 rounded-xl text-xs flex items-center gap-2 ${msg.type === 'success' ? 'bg-emerald-50 text-emerald-800' : 'bg-rose-50 text-rose-800'}`}>
                  {msg.type === 'success' ? <CheckCircle2 className="w-4 h-4" /> : <AlertCircle className="w-4 h-4" />}
                  <span>{msg.text}</span>
                </div>
              )}

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Document Title</label>
                <input
                  type="text"
                  required
                  placeholder="e.g. Graph Traversals and Shortest Paths.pdf"
                  value={materialForm.title}
                  onChange={(e) => setMaterialForm({ ...materialForm, title: e.target.value })}
                  className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Material Type</label>
                <select
                  value={materialForm.materialType}
                  onChange={(e) => setMaterialForm({ ...materialForm, materialType: e.target.value })}
                  className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                >
                  <option value="DOCUMENT">PDF Document / Notes</option>
                  <option value="PRESENTATION">Presentation Slides (PPT)</option>
                  <option value="CODE">Source Code Repository</option>
                  <option value="VIDEO">Video Lecture URL</option>
                </select>
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Document URL</label>
                <input
                  type="text"
                  placeholder="/documents/cs101_unit3_notes.pdf"
                  value={materialForm.fileUrl}
                  onChange={(e) => setMaterialForm({ ...materialForm, fileUrl: e.target.value })}
                  className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800 font-mono"
                />
              </div>

              <div className="pt-2 flex justify-end gap-2 border-t border-slate-100">
                <button type="button" onClick={() => setMaterialModalOpen(false)} className="px-4 py-2 rounded-xl text-xs font-semibold text-slate-600 hover:bg-slate-100">
                  Cancel
                </button>
                <button type="submit" disabled={submitting} className="px-4 py-2 bg-amber-600 hover:bg-amber-700 text-white rounded-xl text-xs font-bold">
                  {submitting ? 'Attaching...' : 'Attach Resource'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
