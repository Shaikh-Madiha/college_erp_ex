'use client';

import React, { useState, useEffect, useCallback } from 'react';
import { Upload, FileText, Download, CheckCircle2, AlertCircle, QrCode, Camera, Printer, ExternalLink, ShieldCheck } from 'lucide-react';
import { QRCodeSVG } from 'qrcode.react';
import apiClient from '@/lib/api';
import { getStoredUser, setStoredUser } from '@/lib/auth';
import { AuthUser, Student } from '@/lib/types';

interface StudentDocument {
  id: number;
  publicId: string;
  documentType: string;
  documentName: string;
  fileUrl: string;
  fileSize?: number;
  contentType?: string;
  createdAt?: string;
}

export default function StudentProfilePage() {
  const [user, setUser] = useState<AuthUser | null>(null);
  const [student, setStudent] = useState<Student | null>(null);
  const [documents, setDocuments] = useState<StudentDocument[]>([]);
  const [photoPreviewUrl, setPhotoPreviewUrl] = useState<string | null>(null);
  const [docType, setDocType] = useState('ID_PROOF');
  const [uploadingPhoto, setUploadingPhoto] = useState(false);
  const [uploadingDoc, setUploadingDoc] = useState(false);
  const [loading, setLoading] = useState(true);
  const [feedback, setFeedback] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  const loadProtectedImage = useCallback(async (url?: string) => {
    if (!url) return;
    try {
      const res = await apiClient.get(url, { responseType: 'blob' });
      const blobUrl = URL.createObjectURL(res.data);
      setPhotoPreviewUrl(blobUrl);
    } catch {
      // ignore if file unavailable
    }
  }, []);

  const loadProfile = useCallback(async () => {
    const stored = getStoredUser();
    setUser(stored);
    try {
      const res = await apiClient.get('/api/v1/auth/me');
      const merged: AuthUser = res.data?.success && res.data?.data ? { ...stored, ...res.data.data } : stored!;
      setUser(merged);
      if (merged) setStoredUser(merged);

      const pubId = merged?.studentPublicId;
      let studentData: Student | null = null;
      if (pubId) {
        const sRes = await apiClient.get(`/api/v1/students/${pubId}`).catch(() => null);
        studentData = sRes?.data?.data || null;
      } else if (merged?.enrolmentNo) {
        const sRes = await apiClient
          .get(`/api/v1/students/enrolment/${encodeURIComponent(merged.enrolmentNo)}`)
          .catch(() => null);
        studentData = sRes?.data?.data || null;
      }

      if (studentData) {
        setStudent(studentData);
        if (studentData.photoUrl) {
          void loadProtectedImage(studentData.photoUrl);
        }
        const docsRes = await apiClient.get(`/api/v1/students/${studentData.publicId}/documents`).catch(() => null);
        if (Array.isArray(docsRes?.data?.data)) {
          setDocuments(docsRes.data.data);
        }
      }
    } catch {
      // keep stored user
    } finally {
      setLoading(false);
    }
  }, [loadProtectedImage]);

  useEffect(() => {
    void loadProfile();
  }, [loadProfile]);

  const handlePhotoUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file || !student?.publicId) return;
    setUploadingPhoto(true);
    setFeedback(null);
    try {
      const formData = new FormData();
      formData.append('file', file);
      const res = await apiClient.post(`/api/v1/students/${student.publicId}/photo`, formData, {
        headers: { 'Content-Type': 'multipart/form-data' },
      });
      const url = res.data?.data?.photoUrl;
      setFeedback({ type: 'success', text: 'Profile photo updated successfully!' });
      if (url) await loadProtectedImage(url);
    } catch (err: any) {
      setFeedback({ type: 'error', text: err.response?.data?.message || 'Failed to upload profile photo' });
    } finally {
      setUploadingPhoto(false);
    }
  };

  const handleDocumentUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file || !student?.publicId) return;
    setUploadingDoc(true);
    setFeedback(null);
    try {
      const formData = new FormData();
      formData.append('file', file);
      const res = await apiClient.post(
        `/api/v1/students/${student.publicId}/documents?documentType=${encodeURIComponent(docType)}`,
        formData,
        { headers: { 'Content-Type': 'multipart/form-data' } }
      );
      if (res.data?.data) {
        setDocuments((prev) => [res.data.data, ...prev]);
      }
      setFeedback({ type: 'success', text: 'Document uploaded successfully!' });
    } catch (err: any) {
      setFeedback({ type: 'error', text: err.response?.data?.message || 'Failed to upload document' });
    } finally {
      setUploadingDoc(false);
      e.target.value = '';
    }
  };

  const handleDownloadFile = async (fileUrl: string, fileName: string) => {
    try {
      const res = await apiClient.get(fileUrl, { responseType: 'blob' });
      const url = URL.createObjectURL(res.data);
      const a = document.createElement('a');
      a.href = url;
      a.download = fileName;
      a.click();
      URL.revokeObjectURL(url);
    } catch {
      setFeedback({ type: 'error', text: 'Failed to download document.' });
    }
  };

  const fullName = user?.firstName
    ? `${user.firstName} ${user.lastName || ''}`.trim()
    : user?.username || 'Student';
  const initials = `${user?.firstName?.[0] || user?.username?.[0] || 'S'}${user?.lastName?.[0] || ''}`.toUpperCase();
  const verifyTargetId = student?.publicId || user?.studentPublicId || '';
  const verifyPath = verifyTargetId ? `/verify/student/${verifyTargetId}` : '';
  const origin = typeof window !== 'undefined' ? window.location.origin : '';
  const qrPayload = verifyPath && origin
    ? `${origin}${verifyPath}`
    : `ERP-ID|${user?.enrolmentNo || user?.username || 'STUDENT'}|${verifyTargetId}`;

  return (
    <div className="space-y-6 max-w-4xl">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 no-print">
        <div>
          <div className="text-xs font-semibold text-sky-600 uppercase tracking-wider">
            Digital Academic Credentials
          </div>
          <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight mt-0.5">
            Student Profile &amp; QR Identity Card
          </h1>
          <p className="text-xs text-slate-500 mt-1">
            Official enrollment records, scannable campus QR ID, and verified document vault.
          </p>
        </div>

        <button
          type="button"
          onClick={() => window.print()}
          disabled={loading && !user}
          className="px-4 py-2 bg-slate-900 hover:bg-slate-800 disabled:opacity-50 text-white rounded-xl text-xs font-bold shadow-sm flex items-center gap-1.5 transition-colors"
        >
          <Printer className="w-4 h-4" />
          <span>Print ID Card</span>
        </button>
      </div>

      {feedback && (
        <div
          className={`p-3 rounded-xl text-xs flex items-center gap-2 border ${
            feedback.type === 'success'
              ? 'bg-emerald-50 text-emerald-800 border-emerald-200'
              : 'bg-rose-50 text-rose-800 border-rose-200'
          }`}
        >
          {feedback.type === 'success' ? (
            <CheckCircle2 className="w-4 h-4 text-emerald-600" />
          ) : (
            <AlertCircle className="w-4 h-4 text-rose-600" />
          )}
          <span>{feedback.text}</span>
        </div>
      )}

      {/* Official ID Card with QR */}
      <div
        id="printable-id-card"
        className="bg-gradient-to-br from-slate-900 via-indigo-950 to-slate-900 rounded-3xl p-6 sm:p-8 text-white border border-slate-800 shadow-2xl relative overflow-hidden"
      >
        <div className="absolute right-0 top-0 bottom-0 w-80 bg-sky-500/10 rounded-full blur-3xl pointer-events-none"></div>

        {loading && !user ? (
          <div className="py-12 text-center text-slate-400 text-xs">Loading student profile...</div>
        ) : (
          <>
            <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-6 pb-6 border-b border-slate-800 relative z-10">
              <div className="flex items-center gap-4">
                <div className="relative group">
                  {photoPreviewUrl ? (
                    // eslint-disable-next-line @next/next/no-img-element
                    <img
                      src={photoPreviewUrl}
                      alt={fullName}
                      className="w-16 h-16 rounded-2xl object-cover border-2 border-sky-400/50 shadow-xl"
                    />
                  ) : (
                    <div className="w-16 h-16 rounded-2xl bg-gradient-to-tr from-sky-500 to-indigo-600 flex items-center justify-center font-black text-2xl text-white shadow-xl shadow-sky-500/25">
                      {initials}
                    </div>
                  )}
                  {student?.publicId && (
                    <label
                      title="Upload profile photo"
                      className="no-print absolute -bottom-1 -right-1 w-6 h-6 rounded-full bg-sky-600 hover:bg-sky-500 text-white flex items-center justify-center cursor-pointer shadow-md"
                    >
                      <Camera className="w-3 h-3" />
                      <input
                        type="file"
                        accept="image/*"
                        onChange={handlePhotoUpload}
                        disabled={uploadingPhoto}
                        className="hidden"
                      />
                    </label>
                  )}
                </div>
                <div>
                  <div className="flex items-center gap-2">
                    <h2 className="text-xl sm:text-2xl font-black text-white">{fullName}</h2>
                    <span className="px-2 py-0.5 rounded-full bg-emerald-500/20 text-emerald-400 border border-emerald-500/30 text-[10px] font-mono font-bold">
                      ACTIVE
                    </span>
                  </div>
                  <p className="text-xs text-slate-400 mt-0.5">
                    {user?.programName || 'Academic Program'}
                    {user?.currentSemester ? ` · Sem ${user.currentSemester}` : ''}
                    {user?.sectionName ? ` (${user.sectionName})` : ''}
                  </p>
                </div>
              </div>

              <div className="flex items-center gap-4">
                <div className="text-left sm:text-right">
                  <div className="text-[10px] uppercase font-bold text-slate-400 tracking-wider">University Enrolment No</div>
                  <div className="font-mono text-sm sm:text-base font-extrabold text-sky-400 tracking-tight">
                    {user?.enrolmentNo || 'Not assigned'}
                  </div>
                  <div className="text-[11px] text-slate-400 font-mono mt-0.5">
                    Roll No: {user?.rollNumber || 'Not assigned'}
                  </div>
                </div>

                <div className="flex flex-col items-center gap-1.5">
                  <div className="rounded-xl bg-white p-2 shadow-lg ring-2 ring-sky-400/30">
                    <QRCodeSVG
                      value={qrPayload}
                      size={92}
                      level="M"
                      includeMargin={false}
                      bgColor="#ffffff"
                      fgColor="#0f172a"
                    />
                  </div>
                  <span className="text-[9px] font-mono text-emerald-300 flex items-center gap-1 font-bold">
                    <ShieldCheck className="w-3 h-3" />
                    SCAN TO VERIFY
                  </span>
                  {verifyPath && (
                    <a
                      href={verifyPath}
                      target="_blank"
                      rel="noreferrer"
                      className="no-print text-[10px] font-semibold text-sky-300 hover:text-sky-200 inline-flex items-center gap-1 underline underline-offset-2"
                    >
                      <ExternalLink className="w-2.5 h-2.5" />
                      <span>Preview QR Card</span>
                    </a>
                  )}
                </div>
              </div>
            </div>

            {/* Identity Details Grid */}
            <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 gap-6 pt-6 text-xs relative z-10">
              <div>
                <span className="text-[10px] uppercase font-bold text-slate-400 tracking-wider block mb-1">
                  Institution
                </span>
                <div className="font-semibold text-slate-200">
                  {user?.collegeName ? `${user.collegeName}${user.collegeCode ? ` (${user.collegeCode})` : ''}` : 'Not assigned'}
                </div>
              </div>

              <div>
                <span className="text-[10px] uppercase font-bold text-slate-400 tracking-wider block mb-1">
                  Email Address
                </span>
                <div className="font-mono text-slate-200">{user?.email || '—'}</div>
              </div>

              <div>
                <span className="text-[10px] uppercase font-bold text-slate-400 tracking-wider block mb-1">
                  Username
                </span>
                <div className="font-mono text-slate-200">@{user?.username || '—'}</div>
              </div>

              <div>
                <span className="text-[10px] uppercase font-bold text-slate-400 tracking-wider block mb-1">
                  Contact Number
                </span>
                <div className="font-mono text-slate-200">{user?.phoneNumber || 'Not provided'}</div>
              </div>

              <div>
                <span className="text-[10px] uppercase font-bold text-slate-400 tracking-wider block mb-1">
                  Program
                </span>
                <div className="font-semibold text-slate-200">{user?.programName || 'Not assigned'}</div>
              </div>

              <div>
                <span className="text-[10px] uppercase font-bold text-slate-400 tracking-wider block mb-1">
                  Semester &amp; Section
                </span>
                <div className="font-semibold text-slate-200">
                  {user?.currentSemester ? `Semester ${user.currentSemester}` : '—'}
                  {user?.sectionName ? ` · ${user.sectionName}` : ''}
                </div>
              </div>
            </div>
          </>
        )}
      </div>

      {/* Admission & Identity Documents Vault */}
      {student?.publicId && (
        <div className="bg-white rounded-2xl border border-slate-200/80 shadow-xs p-6 space-y-4">
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
            <div>
              <h2 className="text-sm font-bold text-slate-900">Student Document Vault</h2>
              <p className="text-xs text-slate-500">
                Upload admission verification documents, transcripts, or identity proofs stored via `/api/v1/files/**`.
              </p>
            </div>

            <div className="flex items-center gap-2">
              <select
                value={docType}
                onChange={(e) => setDocType(e.target.value)}
                className="px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs font-semibold text-slate-700"
              >
                <option value="ID_PROOF">ID Proof</option>
                <option value="TRANSCRIPT">Academic Transcript</option>
                <option value="ADMISSION_LETTER">Admission Letter</option>
                <option value="CERTIFICATE">Certificate</option>
              </select>

              <label className="px-3.5 py-2 bg-sky-600 hover:bg-sky-700 text-white rounded-xl text-xs font-bold flex items-center gap-1.5 cursor-pointer">
                <Upload className="w-3.5 h-3.5" />
                <span>{uploadingDoc ? 'Uploading...' : 'Upload File'}</span>
                <input
                  type="file"
                  onChange={handleDocumentUpload}
                  disabled={uploadingDoc}
                  className="hidden"
                />
              </label>
            </div>
          </div>

          {documents.length === 0 ? (
            <div className="p-6 text-center bg-slate-50 rounded-xl border border-dashed border-slate-200 text-xs text-slate-500">
              No verification documents uploaded yet.
            </div>
          ) : (
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              {documents.map((doc) => (
                <div
                  key={doc.publicId || doc.id}
                  className="p-3 rounded-xl bg-slate-50 border border-slate-200 flex items-center justify-between gap-3 text-xs"
                >
                  <div className="flex items-center gap-2.5 min-w-0">
                    <FileText className="w-4 h-4 text-sky-600 flex-shrink-0" />
                    <div className="min-w-0">
                      <div className="font-semibold text-slate-900 truncate">{doc.documentName}</div>
                      <div className="text-[10px] font-mono text-slate-500">
                        {doc.documentType}
                        {doc.fileSize ? ` · ${(doc.fileSize / 1024).toFixed(1)} KB` : ''}
                      </div>
                    </div>
                  </div>
                  <button
                    type="button"
                    onClick={() => void handleDownloadFile(doc.fileUrl, doc.documentName)}
                    className="px-2.5 py-1 rounded-lg bg-white border border-slate-200 hover:bg-sky-50 text-sky-700 font-semibold flex items-center gap-1"
                  >
                    <Download className="w-3.5 h-3.5" />
                    <span>View</span>
                  </button>
                </div>
              ))}
            </div>
          )}
        </div>
      )}
    </div>
  );
}
