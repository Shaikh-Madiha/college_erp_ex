'use client';

import React, { useEffect, useState } from 'react';
import Link from 'next/link';
import { useParams } from 'next/navigation';
import {
  ShieldCheck,
  ShieldAlert,
  GraduationCap,
  Building2,
  BookOpen,
  Calendar,
  Hash,
  ArrowLeft,
  CheckCircle2,
  Loader2,
} from 'lucide-react';
import { QRCodeSVG } from 'qrcode.react';
import AuthThemeShell from '@/components/shared/AuthThemeShell';

interface VerifiedStudent {
  verified: boolean;
  publicId: string;
  fullName: string;
  initials: string;
  enrolmentNo: string;
  rollNumber?: string;
  collegeName?: string;
  collegeCode?: string;
  departmentName?: string;
  programName?: string;
  programCode?: string;
  currentSemester?: number;
  sectionName?: string;
  academicYear?: string;
  admissionYear?: number;
  status: string;
}

export default function VerifyStudentIdPage() {
  const params = useParams();
  const publicId = String(params?.publicId || '');
  const [student, setStudent] = useState<VerifiedStudent | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [currentUrl, setCurrentUrl] = useState('');

  useEffect(() => {
    if (typeof window !== 'undefined') {
      setCurrentUrl(window.location.href);
    }
    if (!publicId) {
      setError('Invalid ID card verification link.');
      setLoading(false);
      return;
    }

    const rawUrl = process.env.NEXT_PUBLIC_API_URL || 'http://localhost:8080';
    const baseUrl = rawUrl.endsWith('/api/v1') ? rawUrl.slice(0, -7) : rawUrl;

    fetch(`${baseUrl}/api/v1/public/students/verify/${encodeURIComponent(publicId)}`)
      .then(async (res) => {
        const json = await res.json().catch(() => null);
        if (!res.ok || !json?.data) {
          throw new Error(json?.message || 'Student ID card not found or inactive.');
        }
        setStudent(json.data);
      })
      .catch((err: Error) => {
        setError(err.message || 'Unable to verify this student ID card.');
      })
      .finally(() => setLoading(false));
  }, [publicId]);

  return (
    <AuthThemeShell>
    <div className="auth-verify min-h-screen bg-gradient-to-br from-slate-950 via-indigo-950 to-slate-900 flex flex-col items-center justify-center p-4 pt-20 sm:p-6 sm:pt-20">
      <div className="w-full max-w-md space-y-4">
        <div className="flex items-center justify-between text-xs text-slate-400">
          <Link href="/" className="inline-flex items-center gap-1.5 hover:text-white transition-colors">
            <ArrowLeft className="w-3.5 h-3.5" />
            <span>College ERP</span>
          </Link>
          <span className="font-mono text-[10px] uppercase tracking-wider text-sky-400">
            QR Credential Verification
          </span>
        </div>

        {loading ? (
          <div className="bg-white/5 border border-white/10 rounded-3xl p-10 flex flex-col items-center gap-3 text-slate-300 backdrop-blur-md">
            <Loader2 className="w-7 h-7 animate-spin text-sky-400" />
            <span className="text-xs font-mono">Verifying digital credential...</span>
          </div>
        ) : error || !student ? (
          <div className="bg-white rounded-3xl p-8 shadow-2xl text-center space-y-3 border border-rose-100">
            <div className="w-14 h-14 mx-auto rounded-2xl bg-rose-50 text-rose-600 flex items-center justify-center">
              <ShieldAlert className="w-7 h-7" />
            </div>
            <h1 className="text-lg font-extrabold text-slate-900">Verification Failed</h1>
            <p className="text-xs text-slate-500">{error || 'This QR identity credential could not be verified.'}</p>
          </div>
        ) : (
          <div className="bg-white rounded-3xl shadow-2xl overflow-hidden border border-slate-200/80">
            {/* Institution Header Band */}
            <div className="bg-gradient-to-r from-slate-900 via-indigo-900 to-sky-900 px-6 py-5 text-white relative overflow-hidden">
              <div className="absolute -right-8 -top-8 w-32 h-32 rounded-full bg-sky-400/20 blur-2xl pointer-events-none" />
              <div className="flex items-start justify-between gap-3 relative z-10">
                <div className="flex items-center gap-3">
                  <div className="w-10 h-10 rounded-xl bg-white/15 border border-white/25 flex items-center justify-center font-black text-sm">
                    <GraduationCap className="h-5 w-5" aria-hidden="true" />
                  </div>
                  <div>
                    <div className="text-sm font-extrabold leading-tight">
                      {student.collegeName || 'College ERP'}
                    </div>
                    <div className="text-[10px] font-mono text-sky-200 uppercase tracking-wider mt-0.5">
                      Official Student Identity Card {student.collegeCode ? `· ${student.collegeCode}` : ''}
                    </div>
                  </div>
                </div>
                <span
                  className={`inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-[10px] font-bold border ${
                    student.verified
                      ? 'bg-emerald-500/20 text-emerald-200 border-emerald-400/40'
                      : 'bg-rose-500/20 text-rose-200 border-rose-400/40'
                  }`}
                >
                  <ShieldCheck className="w-3 h-3" />
                  <span>{student.verified ? 'VERIFIED' : student.status}</span>
                </span>
              </div>
            </div>

            {/* Identity Body */}
            <div className="p-6 space-y-5">
              <div className="flex items-center gap-4">
                <div className="w-20 h-20 rounded-2xl bg-gradient-to-tr from-sky-600 to-indigo-600 text-white flex items-center justify-center font-black text-2xl shadow-lg shadow-sky-600/20 shrink-0">
                  {student.initials || 'ST'}
                </div>
                <div className="min-w-0">
                  <div className="flex items-center gap-1.5 text-emerald-600 text-[11px] font-bold">
                    <CheckCircle2 className="w-3.5 h-3.5" />
                    <span>Authentic Active Student</span>
                  </div>
                  <h1 className="text-xl font-black text-slate-900 truncate mt-0.5">{student.fullName}</h1>
                  <div className="text-xs text-slate-500 mt-0.5">
                    {student.programName || 'Academic Program'}
                  </div>
                </div>
              </div>

              {/* Core Credential Highlight */}
              <div className="grid grid-cols-2 gap-3 p-3.5 rounded-2xl bg-slate-50 border border-slate-200/80">
                <div>
                  <div className="text-[10px] font-bold uppercase tracking-wider text-slate-400 flex items-center gap-1">
                    <Hash className="w-3 h-3" /> Enrolment No
                  </div>
                  <div className="font-mono text-xs font-extrabold text-sky-700 mt-0.5">
                    {student.enrolmentNo}
                  </div>
                </div>
                <div>
                  <div className="text-[10px] font-bold uppercase tracking-wider text-slate-400 flex items-center gap-1">
                    <GraduationCap className="w-3 h-3" /> Roll Number
                  </div>
                  <div className="font-mono text-xs font-extrabold text-slate-900 mt-0.5">
                    {student.rollNumber || 'Assigned'}
                  </div>
                </div>
              </div>

              {/* Verified Details Grid */}
              <div className="grid grid-cols-2 gap-4 text-xs">
                <div className="space-y-0.5">
                  <div className="text-[10px] font-bold uppercase tracking-wider text-slate-400 flex items-center gap-1">
                    <Building2 className="w-3 h-3" /> Department
                  </div>
                  <div className="font-semibold text-slate-800">{student.departmentName || 'General Studies'}</div>
                </div>

                <div className="space-y-0.5">
                  <div className="text-[10px] font-bold uppercase tracking-wider text-slate-400 flex items-center gap-1">
                    <BookOpen className="w-3 h-3" /> Semester &amp; Section
                  </div>
                  <div className="font-semibold text-slate-800">
                    {student.currentSemester ? `Semester ${student.currentSemester}` : '—'}
                    {student.sectionName ? ` · Sec ${student.sectionName}` : ''}
                  </div>
                </div>

                <div className="space-y-0.5">
                  <div className="text-[10px] font-bold uppercase tracking-wider text-slate-400 flex items-center gap-1">
                    <Calendar className="w-3 h-3" /> Academic Session
                  </div>
                  <div className="font-semibold text-slate-800">{student.academicYear || 'Current Session'}</div>
                </div>

                <div className="space-y-0.5">
                  <div className="text-[10px] font-bold uppercase tracking-wider text-slate-400">
                    Card Status
                  </div>
                  <div className="font-bold text-emerald-700">{student.status}</div>
                </div>
              </div>

              {/* Footer QR & Verification Timestamp */}
              <div className="pt-4 border-t border-slate-100 flex items-center justify-between gap-4">
                <div className="space-y-1">
                  <div className="text-[10px] font-bold uppercase tracking-wider text-slate-400">
                    Privacy-Safe Verification
                  </div>
                  <p className="text-[11px] text-slate-500 leading-snug">
                    Verified against the official institutional directory. Private contact details are hidden.
                  </p>
                </div>
                {currentUrl && (
                  <div className="p-1.5 rounded-xl bg-white border border-slate-200 shrink-0">
                    <QRCodeSVG value={currentUrl} size={60} level="M" bgColor="#ffffff" fgColor="#0f172a" />
                  </div>
                )}
              </div>
            </div>
          </div>
        )}
      </div>
    </div>
    </AuthThemeShell>
  );
}
