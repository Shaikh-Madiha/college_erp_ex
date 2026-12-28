'use client';

import React, { useState, useEffect, useCallback } from 'react';
import { Save, CheckCircle2, AlertCircle, RefreshCw } from 'lucide-react';
import apiClient from '@/lib/api';
import { getStoredUser, setStoredUser } from '@/lib/auth';
import { CollegeSettings } from '@/lib/types';

export default function TenantAdminSettingsPage() {
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [banner, setBanner] = useState<{ type: 'success' | 'error'; text: string } | null>(null);
  const [settings, setSettings] = useState<CollegeSettings>({
    collegeId: 0,
    collegeCode: '',
    collegeName: '',
    activeAcademicSession: '2026-2027',
    attendanceMinimumThreshold: 75,
    gradingScale: '10_POINT_UGC',
    allowLateSubmission: true,
    lateSubmissionPenaltyPercent: 10,
    enableOnlineExamProctoring: true,
  });

  const loadSettings = useCallback(async () => {
    setLoading(true);
    setBanner(null);
    try {
      const user = getStoredUser();
      const res = await apiClient.get('/api/v1/tenant-admin/settings', {
        params: user?.collegeId ? { collegeId: user.collegeId } : {},
      });
      if (res.data?.success && res.data?.data) {
        setSettings(res.data.data);
      }
    } catch (err: unknown) {
      const msg =
        (err as { response?: { data?: { message?: string } } })?.response?.data?.message ||
        'Failed to load institutional settings from server.';
      setBanner({ type: 'error', text: msg });
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadSettings();
  }, [loadSettings]);

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    setBanner(null);
    try {
      const res = await apiClient.put('/api/v1/tenant-admin/settings', {
        collegeId: settings.collegeId || getStoredUser()?.collegeId,
        collegeName: settings.collegeName.trim(),
        activeAcademicSession: settings.activeAcademicSession.trim(),
        attendanceMinimumThreshold: Number(settings.attendanceMinimumThreshold),
        gradingScale: settings.gradingScale,
        allowLateSubmission: settings.allowLateSubmission,
        lateSubmissionPenaltyPercent: Number(settings.lateSubmissionPenaltyPercent),
        enableOnlineExamProctoring: settings.enableOnlineExamProctoring,
      });
      if (res.data?.success && res.data?.data) {
        const updated: CollegeSettings = res.data.data;
        setSettings(updated);
        const currentUser = getStoredUser();
        if (currentUser && updated.collegeName) {
          setStoredUser({ ...currentUser, collegeName: updated.collegeName });
        }
      }
      setBanner({ type: 'success', text: 'Academic settings saved successfully across college scope.' });
      setTimeout(() => setBanner(null), 4000);
    } catch (err: unknown) {
      const msg =
        (err as { response?: { data?: { message?: string } } })?.response?.data?.message ||
        'Failed to save institutional settings.';
      setBanner({ type: 'error', text: msg });
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="space-y-6 max-w-4xl">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <div className="text-xs font-semibold text-indigo-600 uppercase tracking-wider">
            Institutional Governance
          </div>
          <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight mt-0.5">
            Academic Policies & College Settings
          </h1>
          <p className="text-xs text-slate-500 mt-1">
            Configure institutional parameters, attendance shortage thresholds, grading scales, and academic semester guidelines.
          </p>
        </div>

        <button
          type="button"
          onClick={loadSettings}
          disabled={loading}
          className="self-start sm:self-auto px-3 py-2 rounded-xl border border-slate-200 bg-white hover:bg-slate-50 text-slate-600 text-xs font-semibold flex items-center gap-1.5 transition-colors disabled:opacity-50"
        >
          <RefreshCw className={`w-3.5 h-3.5 ${loading ? 'animate-spin' : ''}`} />
          <span>Reload</span>
        </button>
      </div>

      <form onSubmit={handleSave} className="bg-white rounded-2xl border border-slate-200/80 shadow-xs p-6 space-y-6">
        {banner && (
          <div
            className={`p-3 rounded-xl border text-xs flex items-center gap-2 ${
              banner.type === 'success'
                ? 'bg-emerald-50 text-emerald-800 border-emerald-200'
                : 'bg-rose-50 text-rose-800 border-rose-200'
            }`}
          >
            {banner.type === 'success' ? (
              <CheckCircle2 className="w-4 h-4 text-emerald-600 flex-shrink-0" />
            ) : (
              <AlertCircle className="w-4 h-4 text-rose-600 flex-shrink-0" />
            )}
            <span>{banner.text}</span>
          </div>
        )}

        {/* Section 1: Institutional Identity */}
        <div>
          <h2 className="text-xs font-bold text-slate-400 uppercase tracking-wider mb-3">
            Institutional Identity
          </h2>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">College Name</label>
              <input
                type="text"
                required
                disabled={loading}
                value={settings.collegeName}
                onChange={(e) => setSettings({ ...settings, collegeName: e.target.value })}
                className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs text-slate-800 focus:outline-none focus:border-indigo-500 focus:bg-white disabled:opacity-60"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">College Code</label>
              <input
                type="text"
                value={settings.collegeCode || '—'}
                disabled
                className="w-full px-3 py-2 bg-slate-100 border border-slate-200 rounded-xl text-xs text-slate-500 font-mono"
              />
            </div>
          </div>
        </div>

        {/* Section 2: Attendance & Shortage */}
        <div className="pt-4 border-t border-slate-100">
          <h2 className="text-xs font-bold text-slate-400 uppercase tracking-wider mb-3">
            Attendance, Grading & Examination Eligibility
          </h2>
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">
                Minimum Attendance Threshold (%)
              </label>
              <input
                type="number"
                min={50}
                max={100}
                required
                disabled={loading}
                value={settings.attendanceMinimumThreshold}
                onChange={(e) => setSettings({ ...settings, attendanceMinimumThreshold: Number(e.target.value) })}
                className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs text-slate-800 focus:outline-none focus:border-indigo-500 focus:bg-white disabled:opacity-60"
              />
              <span className="text-[11px] text-slate-400 mt-1 block">
                Students below {settings.attendanceMinimumThreshold}% receive shortage alerts.
              </span>
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Active Academic Session</label>
              <input
                type="text"
                required
                disabled={loading}
                value={settings.activeAcademicSession}
                onChange={(e) => setSettings({ ...settings, activeAcademicSession: e.target.value })}
                className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs text-slate-800 font-mono focus:outline-none focus:border-indigo-500 focus:bg-white disabled:opacity-60"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Grading Scale</label>
              <select
                disabled={loading}
                value={settings.gradingScale}
                onChange={(e) => setSettings({ ...settings, gradingScale: e.target.value })}
                className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs text-slate-800 focus:outline-none focus:border-indigo-500 focus:bg-white disabled:opacity-60"
              >
                <option value="10_POINT_UGC">10-Point UGC CBCS</option>
                <option value="4_POINT_GPA">4-Point GPA</option>
                <option value="PERCENTAGE">Percentage Based</option>
              </select>
            </div>
          </div>
        </div>

        {/* Section 3: Assessment & Exams */}
        <div className="pt-4 border-t border-slate-100">
          <h2 className="text-xs font-bold text-slate-400 uppercase tracking-wider mb-3">
            Assessment & Timed Online Quizzes
          </h2>
          <div className="space-y-4">
            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
              <label className="flex items-center gap-3 cursor-pointer">
                <input
                  type="checkbox"
                  disabled={loading}
                  checked={settings.allowLateSubmission}
                  onChange={(e) => setSettings({ ...settings, allowLateSubmission: e.target.checked })}
                  className="rounded border-slate-300 text-indigo-600 focus:ring-indigo-500"
                />
                <div>
                  <span className="text-xs font-semibold text-slate-800 block">Allow Late Submissions</span>
                  <span className="text-[11px] text-slate-500">Enable students to submit after deadline with late penalty marking</span>
                </div>
              </label>

              {settings.allowLateSubmission && (
                <div className="flex items-center gap-2 sm:w-48">
                  <label className="text-[11px] font-semibold text-slate-600 whitespace-nowrap">Penalty (%):</label>
                  <input
                    type="number"
                    min={0}
                    max={100}
                    disabled={loading}
                    value={settings.lateSubmissionPenaltyPercent}
                    onChange={(e) => setSettings({ ...settings, lateSubmissionPenaltyPercent: Number(e.target.value) })}
                    className="w-full px-2.5 py-1.5 bg-slate-50 border border-slate-200 rounded-lg text-xs text-slate-800 font-mono"
                  />
                </div>
              )}
            </div>

            <label className="flex items-center gap-3 cursor-pointer">
              <input
                type="checkbox"
                disabled={loading}
                checked={settings.enableOnlineExamProctoring}
                onChange={(e) => setSettings({ ...settings, enableOnlineExamProctoring: e.target.checked })}
                className="rounded border-slate-300 text-indigo-600 focus:ring-indigo-500"
              />
              <div>
                <span className="text-xs font-semibold text-slate-800 block">Strict Online Exam Timers</span>
                <span className="text-[11px] text-slate-500">Auto-submit examination attempt when countdown reaches 00:00:00</span>
              </div>
            </label>
          </div>
        </div>

        <div className="pt-4 border-t border-slate-100 flex justify-end">
          <button
            type="submit"
            disabled={loading || saving}
            className="px-5 py-2.5 bg-indigo-600 hover:bg-indigo-700 text-white rounded-xl text-xs font-bold shadow-sm shadow-indigo-600/20 flex items-center gap-1.5 transition-all disabled:opacity-50"
          >
            <Save className="w-4 h-4" />
            <span>{saving ? 'Saving...' : 'Save Institutional Regulations'}</span>
          </button>
        </div>
      </form>
    </div>
  );
}
