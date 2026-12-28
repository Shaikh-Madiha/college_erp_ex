'use client';

import React, { useState, useEffect, useCallback } from 'react';
import {
  IndianRupee,
  PlusCircle,
  Download,
  CheckCircle2,
  XCircle,
  RotateCcw,
  SlidersHorizontal,
  Layers,
  CreditCard,
  Receipt,
  AlertTriangle,
  Users,
  X,
} from 'lucide-react';
import apiClient from '@/lib/api';
import StatCard from '@/components/shared/StatCard';
import { getStoredUser } from '@/lib/auth';
import {
  FeeHead,
  FeeStructure,
  StudentFeeDue,
  FeePayment,
  FeeInstallment,
  FeeReceipt,
  FeeStats,
  Program,
  AcademicYear,
} from '@/lib/types';

type TabKey = 'dues' | 'structures' | 'payments';

function formatInr(val?: number | null) {
  return `₹${Number(val ?? 0).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
}

export default function AdminFeesPage() {
  const [activeTab, setActiveTab] = useState<TabKey>('dues');
  const [collegeId, setCollegeId] = useState<number | undefined>(undefined);
  const [stats, setStats] = useState<FeeStats | null>(null);
  const [dues, setDues] = useState<StudentFeeDue[]>([]);
  const [statusFilter, setStatusFilter] = useState<string>('');
  const [heads, setHeads] = useState<FeeHead[]>([]);
  const [structures, setStructures] = useState<FeeStructure[]>([]);
  const [payments, setPayments] = useState<FeePayment[]>([]);
  const [programs, setPrograms] = useState<Program[]>([]);
  const [academicYears, setAcademicYears] = useState<AcademicYear[]>([]);
  const [loading, setLoading] = useState(true);
  const [banner, setBanner] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  // Modals / forms
  const [showHeadModal, setShowHeadModal] = useState(false);
  const [headForm, setHeadForm] = useState({ code: '', name: '', description: '' });

  const [showStructureModal, setShowStructureModal] = useState(false);
  const [structureForm, setStructureForm] = useState({
    name: '',
    programId: '',
    academicYearId: '',
    semesterNumber: '1',
    dueDate: '',
    items: [{ feeHeadId: '', amount: '' }],
  });

  const [paymentModalDue, setPaymentModalDue] = useState<StudentFeeDue | null>(null);
  const [paymentForm, setPaymentForm] = useState({
    amountPaid: '',
    paymentMode: 'CASH',
    transactionReference: '',
    remarks: '',
    idempotencyKey: '',
  });

  const [adjustModalDue, setAdjustModalDue] = useState<StudentFeeDue | null>(null);
  const [adjustForm, setAdjustForm] = useState({
    discountAmount: '0',
    scholarshipAmount: '0',
    lateFeeAmount: '0',
    reason: '',
  });

  const [installmentDue, setInstallmentDue] = useState<StudentFeeDue | null>(null);
  const [installments, setInstallments] = useState<FeeInstallment[]>([]);
  const [installmentCount, setInstallmentCount] = useState(3);

  const [refundPaymentTarget, setRefundPaymentTarget] = useState<FeePayment | null>(null);
  const [refundForm, setRefundForm] = useState({ refundAmount: '', reason: '' });

  const [receiptPreview, setReceiptPreview] = useState<FeeReceipt | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const loadData = useCallback(async (cid?: number, status?: string) => {
    setLoading(true);
    try {
      const params: Record<string, string | number> = {};
      if (cid) params.collegeId = cid;
      const duesParams: Record<string, string | number> = { ...params, size: 50 };
      if (status) duesParams.status = status;

      const [statsRes, duesRes, headsRes, structRes, payRes, progRes, ayRes] = await Promise.all([
        apiClient.get('/api/v1/fees/stats', { params }).catch(() => null),
        apiClient.get('/api/v1/fees/dues', { params: duesParams }).catch(() => null),
        apiClient.get('/api/v1/fees/heads', { params }).catch(() => null),
        apiClient.get('/api/v1/fees/structures', { params }).catch(() => null),
        apiClient.get('/api/v1/fees/payments', { params }).catch(() => null),
        apiClient.get('/api/v1/programs', { params: { ...params, size: 100 } }).catch(() => null),
        apiClient.get('/api/v1/academic-years', { params }).catch(() => null),
      ]);

      if (statsRes?.data?.data) setStats(statsRes.data.data);
      setDues(duesRes?.data?.data?.content || []);
      setHeads(headsRes?.data?.data || []);
      setStructures(structRes?.data?.data || []);
      setPayments(payRes?.data?.data || []);
      setPrograms(Array.isArray(progRes?.data?.data?.content) ? progRes.data.data.content : []);
      setAcademicYears(ayRes?.data?.data || []);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    const u = getStoredUser();
    const cid = u?.collegeId;
    setCollegeId(cid);
    loadData(cid, statusFilter);
  }, [loadData, statusFilter]);

  const showNotice = (type: 'success' | 'error', text: string) => {
    setBanner({ type, text });
    setTimeout(() => setBanner(null), 5000);
  };

  const handleCreateHead = async (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      await apiClient.post('/api/v1/fees/heads', headForm, {
        params: collegeId ? { collegeId } : {},
      });
      setShowHeadModal(false);
      setHeadForm({ code: '', name: '', description: '' });
      showNotice('success', 'Fee head created successfully.');
      loadData(collegeId, statusFilter);
    } catch (err: unknown) {
      const msg = (err as { response?: { data?: { message?: string } } })?.response?.data?.message || 'Failed to create fee head';
      showNotice('error', msg);
    } finally {
      setSubmitting(false);
    }
  };

  const handleCreateStructure = async (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      const validItems = structureForm.items
        .filter((it) => it.feeHeadId && Number(it.amount) > 0)
        .map((it) => ({ feeHeadId: Number(it.feeHeadId), amount: Number(it.amount) }));
      await apiClient.post('/api/v1/fees/structures', {
        collegeId,
        programId: Number(structureForm.programId),
        academicYearId: Number(structureForm.academicYearId),
        semesterNumber: Number(structureForm.semesterNumber),
        name: structureForm.name,
        dueDate: structureForm.dueDate || undefined,
        items: validItems,
      });
      setShowStructureModal(false);
      setStructureForm({
        name: '',
        programId: '',
        academicYearId: '',
        semesterNumber: '1',
        dueDate: '',
        items: [{ feeHeadId: '', amount: '' }],
      });
      showNotice('success', 'Fee structure created.');
      loadData(collegeId, statusFilter);
    } catch (err: unknown) {
      const msg = (err as { response?: { data?: { message?: string } } })?.response?.data?.message || 'Failed to create fee structure';
      showNotice('error', msg);
    } finally {
      setSubmitting(false);
    }
  };

  const handleAssignCohort = async (s: FeeStructure) => {
    try {
      const res = await apiClient.post(`/api/v1/fees/structures/${s.id}/assign-cohort`, null, {
        params: {
          programId: s.programId,
          academicYearId: s.academicYearId,
          semesterNumber: s.semesterNumber,
        },
      });
      const count = res.data?.data?.assignedStudentsCount ?? 0;
      showNotice('success', `Assigned "${s.name}" to ${count} student(s).`);
      loadData(collegeId, statusFilter);
    } catch (err: unknown) {
      const msg = (err as { response?: { data?: { message?: string } } })?.response?.data?.message || 'Cohort assignment failed';
      showNotice('error', msg);
    }
  };

  const openPaymentModal = (due: StudentFeeDue) => {
    setPaymentModalDue(due);
    setPaymentForm({
      amountPaid: String(due.dueAmount),
      paymentMode: 'CASH',
      transactionReference: '',
      remarks: '',
      idempotencyKey: `ADM-${due.id}-${Date.now()}`,
    });
  };

  const handleCollectPayment = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!paymentModalDue) return;
    setSubmitting(true);
    try {
      await apiClient.post('/api/v1/fees/payments', {
        studentFeeDueId: paymentModalDue.id,
        amountPaid: Number(paymentForm.amountPaid),
        paymentMode: paymentForm.paymentMode,
        transactionReference: paymentForm.transactionReference || undefined,
        remarks: paymentForm.remarks || undefined,
        idempotencyKey: paymentForm.idempotencyKey,
      });
      setPaymentModalDue(null);
      showNotice('success', 'Payment collected and receipt generated.');
      loadData(collegeId, statusFilter);
    } catch (err: unknown) {
      const msg = (err as { response?: { data?: { message?: string } } })?.response?.data?.message || 'Payment collection failed';
      showNotice('error', msg);
    } finally {
      setSubmitting(false);
    }
  };

  const openAdjustModal = (due: StudentFeeDue) => {
    setAdjustModalDue(due);
    setAdjustForm({
      discountAmount: String(due.discountAmount ?? 0),
      scholarshipAmount: String(due.scholarshipAmount ?? 0),
      lateFeeAmount: String(due.lateFeeAmount ?? 0),
      reason: due.discountReason || '',
    });
  };

  const handleApplyAdjustment = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!adjustModalDue) return;
    setSubmitting(true);
    try {
      await apiClient.put(`/api/v1/fees/dues/${adjustModalDue.id}/adjustments`, {
        discountAmount: Number(adjustForm.discountAmount || 0),
        scholarshipAmount: Number(adjustForm.scholarshipAmount || 0),
        lateFeeAmount: Number(adjustForm.lateFeeAmount || 0),
        reason: adjustForm.reason || undefined,
      });
      setAdjustModalDue(null);
      showNotice('success', 'Due adjustment applied.');
      loadData(collegeId, statusFilter);
    } catch (err: unknown) {
      const msg = (err as { response?: { data?: { message?: string } } })?.response?.data?.message || 'Adjustment failed';
      showNotice('error', msg);
    } finally {
      setSubmitting(false);
    }
  };

  const openInstallmentsModal = async (due: StudentFeeDue) => {
    setInstallmentDue(due);
    try {
      const res = await apiClient.get(`/api/v1/fees/dues/${due.id}/installments`);
      setInstallments(res.data?.data || []);
    } catch {
      setInstallments([]);
    }
  };

  const handleCreateInstallments = async () => {
    if (!installmentDue) return;
    setSubmitting(true);
    try {
      const res = await apiClient.post(`/api/v1/fees/dues/${installmentDue.id}/installments`, {
        installmentCount,
      });
      setInstallments(res.data?.data || []);
      showNotice('success', `Created ${installmentCount}-installment plan.`);
      loadData(collegeId, statusFilter);
    } catch (err: unknown) {
      const msg = (err as { response?: { data?: { message?: string } } })?.response?.data?.message || 'Failed to create installment plan';
      showNotice('error', msg);
    } finally {
      setSubmitting(false);
    }
  };

  const handleVerifyPayment = async (payment: FeePayment, verifiedStatus: 'VERIFIED' | 'REJECTED') => {
    try {
      await apiClient.post(`/api/v1/fees/payments/${payment.publicId}/verify`, {
        verifiedStatus,
        remarks: verifiedStatus === 'VERIFIED' ? 'Verified by Accounts Admin' : 'Rejected by Accounts Admin',
      });
      showNotice('success', `Payment ${payment.receiptNumber} marked ${verifiedStatus}.`);
      loadData(collegeId, statusFilter);
    } catch (err: unknown) {
      const msg = (err as { response?: { data?: { message?: string } } })?.response?.data?.message || 'Verification failed';
      showNotice('error', msg);
    }
  };

  const handleRefundPayment = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!refundPaymentTarget) return;
    setSubmitting(true);
    try {
      await apiClient.post(`/api/v1/fees/payments/${refundPaymentTarget.publicId}/refund`, {
        refundAmount: Number(refundForm.refundAmount),
        reason: refundForm.reason,
      });
      setRefundPaymentTarget(null);
      setRefundForm({ refundAmount: '', reason: '' });
      showNotice('success', 'Payment refund recorded and ledger updated.');
      loadData(collegeId, statusFilter);
    } catch (err: unknown) {
      const msg = (err as { response?: { data?: { message?: string } } })?.response?.data?.message || 'Refund failed';
      showNotice('error', msg);
    } finally {
      setSubmitting(false);
    }
  };

  const handleViewReceipt = async (receiptNumber: string) => {
    try {
      const res = await apiClient.get(`/api/v1/fees/receipts/${receiptNumber}`);
      setReceiptPreview(res.data?.data || null);
    } catch {
      showNotice('error', 'Unable to load receipt details.');
    }
  };

  const handleDownloadPdf = async (receiptNumber: string) => {
    try {
      const res = await apiClient.get(`/api/v1/fees/receipts/${receiptNumber}/pdf`, {
        responseType: 'blob',
      });
      const blob = new Blob([res.data], { type: 'application/pdf' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `fee-receipt-${receiptNumber}.pdf`;
      document.body.appendChild(a);
      a.click();
      a.remove();
      URL.revokeObjectURL(url);
    } catch {
      showNotice('error', 'Failed to download PDF receipt.');
    }
  };

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <div className="text-xs font-semibold text-emerald-600 uppercase tracking-wider">
            Revenue & Student Ledger
          </div>
          <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight mt-0.5">
            Fees, Billing & Receipts Studio
          </h1>
          <p className="text-xs text-slate-500 mt-1">
            Configure fee structures, assign cohort dues, manage scholarships/installments, verify payments, and issue official PDF receipts.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <button
            onClick={() => setShowHeadModal(true)}
            className="px-3.5 py-2 rounded-xl bg-white border border-slate-200 hover:bg-slate-50 text-slate-700 text-xs font-bold flex items-center gap-1.5"
          >
            <PlusCircle className="w-4 h-4 text-emerald-600" />
            <span>New Fee Head</span>
          </button>
          <button
            onClick={() => setShowStructureModal(true)}
            className="px-3.5 py-2 rounded-xl bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-bold shadow-sm shadow-emerald-600/20 flex items-center gap-1.5"
          >
            <Layers className="w-4 h-4" />
            <span>Create Fee Structure</span>
          </button>
        </div>
      </div>

      {banner && (
        <div
          className={`p-3.5 rounded-xl border text-xs flex items-center gap-2 ${
            banner.type === 'success'
              ? 'bg-emerald-50 text-emerald-800 border-emerald-200'
              : 'bg-rose-50 text-rose-800 border-rose-200'
          }`}
        >
          {banner.type === 'success' ? (
            <CheckCircle2 className="w-4 h-4 text-emerald-600 flex-shrink-0" />
          ) : (
            <AlertTriangle className="w-4 h-4 text-rose-600 flex-shrink-0" />
          )}
          <span>{banner.text}</span>
        </div>
      )}

      {/* KPIs */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <StatCard
          title="Total Collected"
          value={formatInr(stats?.totalCollected)}
          subtitle={`${stats?.totalTransactions ?? 0} verified transaction(s)`}
          icon={IndianRupee}
          color="emerald"
        />
        <StatCard
          title="Pending Balance"
          value={formatInr(stats?.totalPending)}
          subtitle={`${stats?.totalPendingStudents ?? 0} pending student account(s)`}
          icon={CreditCard}
          color="amber"
        />
        <StatCard
          title="Overdue Accounts"
          value={stats?.totalOverdueStudents ?? 0}
          subtitle="Requires late-fee or follow-up"
          icon={AlertTriangle}
          color="rose"
        />
        <StatCard
          title="Cleared Students"
          value={stats?.totalPaidStudents ?? 0}
          subtitle="Zero remaining balance"
          icon={Users}
          color="sky"
        />
      </div>

      {/* Tabs */}
      <div className="flex items-center gap-2 border-b border-slate-200">
        {[
          { key: 'dues', label: `Student Dues Ledger (${dues.length})` },
          { key: 'structures', label: `Fee Structures & Heads (${structures.length})` },
          { key: 'payments', label: `Payments, Verification & Refunds (${payments.length})` },
        ].map((tab) => (
          <button
            key={tab.key}
            onClick={() => setActiveTab(tab.key as TabKey)}
            className={`px-4 py-2.5 text-xs font-bold border-b-2 transition-colors ${
              activeTab === tab.key
                ? 'border-emerald-600 text-emerald-700'
                : 'border-transparent text-slate-500 hover:text-slate-800'
            }`}
          >
            {tab.label}
          </button>
        ))}
      </div>

      {/* Tab 1: Dues Ledger */}
      {activeTab === 'dues' && (
        <div className="bg-white rounded-2xl border border-slate-200/80 shadow-xs overflow-hidden">
          <div className="p-4 border-b border-slate-100 flex flex-wrap items-center justify-between gap-3">
            <span className="text-xs font-bold text-slate-800 uppercase tracking-wider">
              Student Dues & Adjustments
            </span>
            <select
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value)}
              className="px-3 py-1.5 bg-slate-50 border border-slate-200 rounded-xl text-xs font-semibold text-slate-700"
            >
              <option value="">All Statuses</option>
              <option value="PENDING">Pending</option>
              <option value="PARTIAL">Partial</option>
              <option value="PAID">Paid</option>
              <option value="OVERDUE">Overdue</option>
            </select>
          </div>

          {loading ? (
            <div className="p-8 text-center text-xs text-slate-500">Loading dues ledger...</div>
          ) : dues.length === 0 ? (
            <div className="p-8 text-center text-xs text-slate-500">
              No student fee dues found. Create a Fee Structure and click &ldquo;Assign to Cohort&rdquo; to generate dues.
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs text-slate-600">
                <thead className="bg-slate-50 text-[11px] font-semibold text-slate-500 uppercase tracking-wider border-b border-slate-100">
                  <tr>
                    <th className="px-4 py-3">Student</th>
                    <th className="px-4 py-3">Fee Structure</th>
                    <th className="px-4 py-3">Gross / Adj</th>
                    <th className="px-4 py-3">Paid</th>
                    <th className="px-4 py-3">Balance Due</th>
                    <th className="px-4 py-3">Status</th>
                    <th className="px-4 py-3 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {dues.map((d) => (
                    <tr key={d.id} className="hover:bg-slate-50/60">
                      <td className="px-4 py-3">
                        <div className="font-bold text-slate-900">{d.studentName}</div>
                        <div className="text-[11px] font-mono text-slate-500">{d.studentEnrolmentNo}</div>
                      </td>
                      <td className="px-4 py-3">
                        <div className="font-semibold text-slate-800">{d.feeStructureName}</div>
                        <div className="text-[11px] text-slate-400">
                          Sem {d.semesterNumber} · {d.installmentPlan || 'FULL'}
                        </div>
                      </td>
                      <td className="px-4 py-3 font-mono">
                        <div>{formatInr(d.totalAmount)}</div>
                        {(Number(d.discountAmount) > 0 || Number(d.scholarshipAmount) > 0 || Number(d.lateFeeAmount) > 0) && (
                          <div className="text-[10px] text-slate-400">
                            -{formatInr((d.discountAmount ?? 0) + (d.scholarshipAmount ?? 0))} / +{formatInr(d.lateFeeAmount)}
                          </div>
                        )}
                      </td>
                      <td className="px-4 py-3 font-mono text-emerald-700 font-semibold">{formatInr(d.paidAmount)}</td>
                      <td className="px-4 py-3 font-mono font-bold text-slate-900">{formatInr(d.dueAmount)}</td>
                      <td className="px-4 py-3">
                        <span
                          className={`px-2 py-0.5 rounded-full text-[10px] font-bold border ${
                            d.status === 'PAID'
                              ? 'bg-emerald-50 text-emerald-700 border-emerald-200'
                              : d.status === 'OVERDUE'
                              ? 'bg-rose-50 text-rose-700 border-rose-200'
                              : d.status === 'PARTIAL'
                              ? 'bg-sky-50 text-sky-700 border-sky-200'
                              : 'bg-amber-50 text-amber-700 border-amber-200'
                          }`}
                        >
                          {d.status}
                        </span>
                      </td>
                      <td className="px-4 py-3 text-right space-x-1.5 whitespace-nowrap">
                        {d.dueAmount > 0 && (
                          <button
                            onClick={() => openPaymentModal(d)}
                            className="px-2.5 py-1 rounded-lg bg-emerald-600 hover:bg-emerald-700 text-white text-[11px] font-bold"
                          >
                            Collect
                          </button>
                        )}
                        <button
                          onClick={() => openAdjustModal(d)}
                          className="px-2.5 py-1 rounded-lg bg-slate-100 hover:bg-slate-200 text-slate-700 text-[11px] font-semibold inline-flex items-center gap-1"
                        >
                          <SlidersHorizontal className="w-3 h-3" />
                          <span>Adjust</span>
                        </button>
                        <button
                          onClick={() => openInstallmentsModal(d)}
                          className="px-2.5 py-1 rounded-lg bg-indigo-50 hover:bg-indigo-100 text-indigo-700 text-[11px] font-semibold"
                        >
                          Installments
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      )}

      {/* Tab 2: Structures & Heads */}
      {activeTab === 'structures' && (
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          <div className="bg-white rounded-2xl border border-slate-200/80 p-5 space-y-3">
            <div className="flex items-center justify-between">
              <h2 className="text-xs font-bold text-slate-800 uppercase tracking-wider">Fee Heads</h2>
              <button
                onClick={() => setShowHeadModal(true)}
                className="text-xs font-bold text-emerald-600 hover:underline"
              >
                + Add
              </button>
            </div>
            {heads.length === 0 ? (
              <p className="text-xs text-slate-500">No fee heads configured yet.</p>
            ) : (
              <div className="space-y-2">
                {heads.map((h) => (
                  <div key={h.id} className="p-3 rounded-xl bg-slate-50 border border-slate-200/70">
                    <div className="flex items-center justify-between">
                      <span className="text-xs font-bold text-slate-900">{h.name}</span>
                      <span className="text-[10px] font-mono px-1.5 py-0.5 rounded bg-white border border-slate-200 text-slate-600">
                        {h.code}
                      </span>
                    </div>
                    {h.description && <p className="text-[11px] text-slate-500 mt-1">{h.description}</p>}
                  </div>
                ))}
              </div>
            )}
          </div>

          <div className="lg:col-span-2 bg-white rounded-2xl border border-slate-200/80 p-5 space-y-4">
            <h2 className="text-xs font-bold text-slate-800 uppercase tracking-wider">
              Semester Fee Structures
            </h2>
            {structures.length === 0 ? (
              <p className="text-xs text-slate-500">No fee structures created yet.</p>
            ) : (
              <div className="space-y-3">
                {structures.map((s) => (
                  <div key={s.id} className="p-4 rounded-xl border border-slate-200/80 bg-slate-50/50 space-y-3">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <div>
                        <div className="text-sm font-bold text-slate-900">{s.name}</div>
                        <div className="text-[11px] text-slate-500">
                          {s.programName} · Sem {s.semesterNumber} · {s.academicYearName}
                        </div>
                      </div>
                      <div className="flex items-center gap-3">
                        <span className="text-sm font-black font-mono text-emerald-700">
                          {formatInr(s.totalAmount)}
                        </span>
                        <button
                          onClick={() => handleAssignCohort(s)}
                          className="px-3 py-1.5 rounded-lg bg-slate-900 hover:bg-slate-800 text-white text-[11px] font-bold"
                        >
                          Assign to Cohort
                        </button>
                      </div>
                    </div>
                    <div className="flex flex-wrap gap-2">
                      {s.items.map((it) => (
                        <span
                          key={it.id}
                          className="text-[11px] px-2.5 py-1 rounded-lg bg-white border border-slate-200 text-slate-700 font-medium"
                        >
                          {it.feeHeadName}: <span className="font-mono font-bold">{formatInr(it.amount)}</span>
                        </span>
                      ))}
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      )}

      {/* Tab 3: Payments, Verification & Refunds */}
      {activeTab === 'payments' && (
        <div className="bg-white rounded-2xl border border-slate-200/80 shadow-xs overflow-hidden">
          {payments.length === 0 ? (
            <div className="p-8 text-center text-xs text-slate-500">No fee payments recorded yet.</div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs text-slate-600">
                <thead className="bg-slate-50 text-[11px] font-semibold text-slate-500 uppercase tracking-wider border-b border-slate-100">
                  <tr>
                    <th className="px-4 py-3">Receipt</th>
                    <th className="px-4 py-3">Student</th>
                    <th className="px-4 py-3">Mode / Ref</th>
                    <th className="px-4 py-3">Amount</th>
                    <th className="px-4 py-3">Verification</th>
                    <th className="px-4 py-3">Status</th>
                    <th className="px-4 py-3 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {payments.map((p) => (
                    <tr key={p.id} className="hover:bg-slate-50/60">
                      <td className="px-4 py-3 font-mono font-bold text-slate-900">{p.receiptNumber}</td>
                      <td className="px-4 py-3">
                        <div className="font-semibold text-slate-900">{p.studentName}</div>
                        <div className="text-[11px] font-mono text-slate-500">{p.studentEnrolmentNo}</div>
                      </td>
                      <td className="px-4 py-3">
                        <div className="font-semibold">{p.paymentMode}</div>
                        <div className="text-[11px] font-mono text-slate-400">{p.transactionReference || '—'}</div>
                      </td>
                      <td className="px-4 py-3 font-mono font-bold text-slate-900">
                        <div>{formatInr(p.amountPaid)}</div>
                        {Number(p.refundAmount) > 0 && (
                          <div className="text-[10px] text-rose-600">Refunded: {formatInr(p.refundAmount)}</div>
                        )}
                      </td>
                      <td className="px-4 py-3">
                        <span
                          className={`px-2 py-0.5 rounded-full text-[10px] font-bold border ${
                            p.verifiedStatus === 'VERIFIED'
                              ? 'bg-emerald-50 text-emerald-700 border-emerald-200'
                              : p.verifiedStatus === 'REJECTED'
                              ? 'bg-rose-50 text-rose-700 border-rose-200'
                              : 'bg-amber-50 text-amber-700 border-amber-200'
                          }`}
                        >
                          {p.verifiedStatus || 'VERIFIED'}
                        </span>
                      </td>
                      <td className="px-4 py-3 font-bold text-[11px]">{p.status}</td>
                      <td className="px-4 py-3 text-right space-x-1 whitespace-nowrap">
                        <button
                          onClick={() => handleViewReceipt(p.receiptNumber)}
                          className="px-2 py-1 rounded-lg bg-slate-100 hover:bg-slate-200 text-slate-700 text-[11px] font-semibold inline-flex items-center gap-1"
                        >
                          <Receipt className="w-3 h-3" />
                          <span>View</span>
                        </button>
                        <button
                          onClick={() => handleDownloadPdf(p.receiptNumber)}
                          className="px-2 py-1 rounded-lg bg-sky-50 hover:bg-sky-100 text-sky-700 text-[11px] font-semibold inline-flex items-center gap-1"
                        >
                          <Download className="w-3 h-3" />
                          <span>PDF</span>
                        </button>
                        {p.verifiedStatus === 'PENDING_VERIFICATION' && p.status === 'SUCCESS' && (
                          <>
                            <button
                              onClick={() => handleVerifyPayment(p, 'VERIFIED')}
                              className="px-2 py-1 rounded-lg bg-emerald-600 text-white text-[11px] font-bold inline-flex items-center gap-1"
                            >
                              <CheckCircle2 className="w-3 h-3" />
                              <span>Verify</span>
                            </button>
                            <button
                              onClick={() => handleVerifyPayment(p, 'REJECTED')}
                              className="px-2 py-1 rounded-lg bg-rose-600 text-white text-[11px] font-bold inline-flex items-center gap-1"
                            >
                              <XCircle className="w-3 h-3" />
                              <span>Reject</span>
                            </button>
                          </>
                        )}
                        {p.status === 'SUCCESS' && (
                          <button
                            onClick={() => {
                              setRefundPaymentTarget(p);
                              setRefundForm({
                                refundAmount: String(p.amountPaid - (p.refundAmount ?? 0)),
                                reason: '',
                              });
                            }}
                            className="px-2 py-1 rounded-lg bg-amber-50 hover:bg-amber-100 text-amber-800 text-[11px] font-semibold inline-flex items-center gap-1"
                          >
                            <RotateCcw className="w-3 h-3" />
                            <span>Refund</span>
                          </button>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      )}

      {/* Modal: Create Fee Head */}
      {showHeadModal && (
        <div className="fixed inset-0 z-50 bg-slate-900/50 flex items-center justify-center p-4">
          <form onSubmit={handleCreateHead} className="bg-white rounded-2xl max-w-md w-full p-6 space-y-4 shadow-xl">
            <div className="flex items-center justify-between">
              <h3 className="text-sm font-bold text-slate-900">Create Fee Head</h3>
              <button type="button" onClick={() => setShowHeadModal(false)}>
                <X className="w-4 h-4 text-slate-400" />
              </button>
            </div>
            <input
              required
              placeholder="Code (e.g. TUITION, LAB)"
              value={headForm.code}
              onChange={(e) => setHeadForm({ ...headForm, code: e.target.value })}
              className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs"
            />
            <input
              required
              placeholder="Fee Head Name (e.g. Tuition Fee)"
              value={headForm.name}
              onChange={(e) => setHeadForm({ ...headForm, name: e.target.value })}
              className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs"
            />
            <textarea
              placeholder="Description (optional)"
              value={headForm.description}
              onChange={(e) => setHeadForm({ ...headForm, description: e.target.value })}
              className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs"
              rows={2}
            />
            <div className="flex justify-end gap-2">
              <button type="button" onClick={() => setShowHeadModal(false)} className="px-4 py-2 text-xs font-semibold text-slate-600">
                Cancel
              </button>
              <button disabled={submitting} type="submit" className="px-4 py-2 bg-emerald-600 text-white rounded-xl text-xs font-bold">
                {submitting ? 'Saving...' : 'Create Head'}
              </button>
            </div>
          </form>
        </div>
      )}

      {/* Modal: Create Fee Structure */}
      {showStructureModal && (
        <div className="fixed inset-0 z-50 bg-slate-900/50 flex items-center justify-center p-4">
          <form onSubmit={handleCreateStructure} className="bg-white rounded-2xl max-w-lg w-full p-6 space-y-4 shadow-xl max-h-[90vh] overflow-y-auto">
            <div className="flex items-center justify-between">
              <h3 className="text-sm font-bold text-slate-900">Create Fee Structure</h3>
              <button type="button" onClick={() => setShowStructureModal(false)}>
                <X className="w-4 h-4 text-slate-400" />
              </button>
            </div>
            <input
              required
              placeholder="Structure Name (e.g. B.Tech CSE Sem 1 Fee 2026)"
              value={structureForm.name}
              onChange={(e) => setStructureForm({ ...structureForm, name: e.target.value })}
              className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs"
            />
            <div className="grid grid-cols-2 gap-3">
              <select
                required
                value={structureForm.programId}
                onChange={(e) => setStructureForm({ ...structureForm, programId: e.target.value })}
                className="px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs"
              >
                <option value="">Select Program</option>
                {programs.map((p) => (
                  <option key={p.id} value={p.id}>
                    {p.code} - {p.name}
                  </option>
                ))}
              </select>
              <select
                required
                value={structureForm.academicYearId}
                onChange={(e) => setStructureForm({ ...structureForm, academicYearId: e.target.value })}
                className="px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs"
              >
                <option value="">Academic Year</option>
                {academicYears.map((ay) => (
                  <option key={ay.id} value={ay.id}>
                    {ay.yearName}
                  </option>
                ))}
              </select>
              <input
                type="number"
                min={1}
                max={12}
                required
                placeholder="Semester"
                value={structureForm.semesterNumber}
                onChange={(e) => setStructureForm({ ...structureForm, semesterNumber: e.target.value })}
                className="px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs"
              />
              <input
                type="date"
                value={structureForm.dueDate}
                onChange={(e) => setStructureForm({ ...structureForm, dueDate: e.target.value })}
                className="px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs"
              />
            </div>

            <div className="space-y-2">
              <div className="flex items-center justify-between">
                <span className="text-xs font-bold text-slate-700">Fee Head Breakdown</span>
                <button
                  type="button"
                  onClick={() =>
                    setStructureForm({
                      ...structureForm,
                      items: [...structureForm.items, { feeHeadId: '', amount: '' }],
                    })
                  }
                  className="text-xs font-bold text-emerald-600"
                >
                  + Add Row
                </button>
              </div>
              {structureForm.items.map((item, idx) => (
                <div key={idx} className="grid grid-cols-2 gap-2">
                  <select
                    required
                    value={item.feeHeadId}
                    onChange={(e) => {
                      const next = [...structureForm.items];
                      next[idx].feeHeadId = e.target.value;
                      setStructureForm({ ...structureForm, items: next });
                    }}
                    className="px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs"
                  >
                    <option value="">Fee Head</option>
                    {heads.map((h) => (
                      <option key={h.id} value={h.id}>
                        {h.name} ({h.code})
                      </option>
                    ))}
                  </select>
                  <input
                    type="number"
                    min="1"
                    step="0.01"
                    required
                    placeholder="Amount (INR)"
                    value={item.amount}
                    onChange={(e) => {
                      const next = [...structureForm.items];
                      next[idx].amount = e.target.value;
                      setStructureForm({ ...structureForm, items: next });
                    }}
                    className="px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs"
                  />
                </div>
              ))}
            </div>

            <div className="flex justify-end gap-2">
              <button type="button" onClick={() => setShowStructureModal(false)} className="px-4 py-2 text-xs font-semibold text-slate-600">
                Cancel
              </button>
              <button disabled={submitting} type="submit" className="px-4 py-2 bg-emerald-600 text-white rounded-xl text-xs font-bold">
                {submitting ? 'Creating...' : 'Save Structure'}
              </button>
            </div>
          </form>
        </div>
      )}

      {/* Modal: Collect Payment */}
      {paymentModalDue && (
        <div className="fixed inset-0 z-50 bg-slate-900/50 flex items-center justify-center p-4">
          <form onSubmit={handleCollectPayment} className="bg-white rounded-2xl max-w-md w-full p-6 space-y-4 shadow-xl">
            <div className="flex items-center justify-between">
              <h3 className="text-sm font-bold text-slate-900">Collect Payment · {paymentModalDue.studentName}</h3>
              <button type="button" onClick={() => setPaymentModalDue(null)}>
                <X className="w-4 h-4 text-slate-400" />
              </button>
            </div>
            <div className="text-xs text-slate-500">
              Remaining Balance: <span className="font-mono font-bold text-slate-900">{formatInr(paymentModalDue.dueAmount)}</span>
            </div>
            <input
              type="number"
              step="0.01"
              min="1"
              max={paymentModalDue.dueAmount}
              required
              value={paymentForm.amountPaid}
              onChange={(e) => setPaymentForm({ ...paymentForm, amountPaid: e.target.value })}
              className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs"
              placeholder="Amount Paid"
            />
            <select
              value={paymentForm.paymentMode}
              onChange={(e) => setPaymentForm({ ...paymentForm, paymentMode: e.target.value })}
              className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs"
            >
              <option value="CASH">CASH</option>
              <option value="UPI">UPI</option>
              <option value="BANK_TRANSFER">BANK_TRANSFER</option>
              <option value="DEMAND_DRAFT">DEMAND_DRAFT</option>
              <option value="CARD">CARD</option>
              <option value="NET_BANKING">NET_BANKING</option>
            </select>
            {paymentForm.paymentMode !== 'CASH' && (
              <input
                required
                placeholder="Transaction Reference / UTR"
                value={paymentForm.transactionReference}
                onChange={(e) => setPaymentForm({ ...paymentForm, transactionReference: e.target.value })}
                className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs"
              />
            )}
            <input
              placeholder="Remarks (optional)"
              value={paymentForm.remarks}
              onChange={(e) => setPaymentForm({ ...paymentForm, remarks: e.target.value })}
              className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs"
            />
            <div className="flex justify-end gap-2">
              <button type="button" onClick={() => setPaymentModalDue(null)} className="px-4 py-2 text-xs font-semibold text-slate-600">
                Cancel
              </button>
              <button disabled={submitting} type="submit" className="px-4 py-2 bg-emerald-600 text-white rounded-xl text-xs font-bold">
                {submitting ? 'Recording...' : 'Confirm Collection'}
              </button>
            </div>
          </form>
        </div>
      )}

      {/* Modal: Adjustments */}
      {adjustModalDue && (
        <div className="fixed inset-0 z-50 bg-slate-900/50 flex items-center justify-center p-4">
          <form onSubmit={handleApplyAdjustment} className="bg-white rounded-2xl max-w-md w-full p-6 space-y-4 shadow-xl">
            <div className="flex items-center justify-between">
              <h3 className="text-sm font-bold text-slate-900">Adjust Due · {adjustModalDue.studentName}</h3>
              <button type="button" onClick={() => setAdjustModalDue(null)}>
                <X className="w-4 h-4 text-slate-400" />
              </button>
            </div>
            <div className="space-y-3">
              <div>
                <label className="text-[11px] font-semibold text-slate-600">Discount Amount (INR)</label>
                <input
                  type="number"
                  min="0"
                  step="0.01"
                  value={adjustForm.discountAmount}
                  onChange={(e) => setAdjustForm({ ...adjustForm, discountAmount: e.target.value })}
                  className="w-full mt-1 px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs"
                />
              </div>
              <div>
                <label className="text-[11px] font-semibold text-slate-600">Scholarship Waiver (INR)</label>
                <input
                  type="number"
                  min="0"
                  step="0.01"
                  value={adjustForm.scholarshipAmount}
                  onChange={(e) => setAdjustForm({ ...adjustForm, scholarshipAmount: e.target.value })}
                  className="w-full mt-1 px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs"
                />
              </div>
              <div>
                <label className="text-[11px] font-semibold text-slate-600">Late Fee Penalty (INR)</label>
                <input
                  type="number"
                  min="0"
                  step="0.01"
                  value={adjustForm.lateFeeAmount}
                  onChange={(e) => setAdjustForm({ ...adjustForm, lateFeeAmount: e.target.value })}
                  className="w-full mt-1 px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs"
                />
              </div>
              <div>
                <label className="text-[11px] font-semibold text-slate-600">Reason / Sanction Reference</label>
                <input
                  value={adjustForm.reason}
                  onChange={(e) => setAdjustForm({ ...adjustForm, reason: e.target.value })}
                  className="w-full mt-1 px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs"
                  placeholder="Merit Scholarship / Late Payment"
                />
              </div>
            </div>
            <div className="flex justify-end gap-2">
              <button type="button" onClick={() => setAdjustModalDue(null)} className="px-4 py-2 text-xs font-semibold text-slate-600">
                Cancel
              </button>
              <button disabled={submitting} type="submit" className="px-4 py-2 bg-slate-900 text-white rounded-xl text-xs font-bold">
                {submitting ? 'Applying...' : 'Apply Adjustment'}
              </button>
            </div>
          </form>
        </div>
      )}

      {/* Modal: Installment Plan */}
      {installmentDue && (
        <div className="fixed inset-0 z-50 bg-slate-900/50 flex items-center justify-center p-4">
          <div className="bg-white rounded-2xl max-w-md w-full p-6 space-y-4 shadow-xl">
            <div className="flex items-center justify-between">
              <h3 className="text-sm font-bold text-slate-900">Installment Schedule · {installmentDue.studentName}</h3>
              <button type="button" onClick={() => setInstallmentDue(null)}>
                <X className="w-4 h-4 text-slate-400" />
              </button>
            </div>
            {installments.length === 0 ? (
              <div className="space-y-3">
                <p className="text-xs text-slate-500">
                  Split remaining balance ({formatInr(installmentDue.dueAmount)}) into monthly installments:
                </p>
                <div className="flex items-center gap-3">
                  <select
                    value={installmentCount}
                    onChange={(e) => setInstallmentCount(Number(e.target.value))}
                    className="px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs flex-1"
                  >
                    {[2, 3, 4, 5, 6].map((n) => (
                      <option key={n} value={n}>
                        {n} Monthly Installments
                      </option>
                    ))}
                  </select>
                  <button
                    disabled={submitting || installmentDue.dueAmount <= 0}
                    onClick={handleCreateInstallments}
                    className="px-4 py-2 bg-indigo-600 disabled:opacity-50 text-white rounded-xl text-xs font-bold"
                  >
                    Generate Plan
                  </button>
                </div>
              </div>
            ) : (
              <div className="space-y-2">
                {installments.map((inst) => (
                  <div key={inst.id} className="p-3 rounded-xl bg-slate-50 border border-slate-200 flex items-center justify-between text-xs">
                    <div>
                      <div className="font-bold text-slate-800">Installment #{inst.installmentNumber}</div>
                      <div className="text-[11px] text-slate-500">Due: {inst.dueDate}</div>
                    </div>
                    <div className="text-right">
                      <div className="font-mono font-bold text-slate-900">{formatInr(inst.amount)}</div>
                      <div className="text-[10px] font-semibold text-emerald-700">
                        Paid: {formatInr(inst.paidAmount)} · {inst.status}
                      </div>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      )}

      {/* Modal: Refund */}
      {refundPaymentTarget && (
        <div className="fixed inset-0 z-50 bg-slate-900/50 flex items-center justify-center p-4">
          <form onSubmit={handleRefundPayment} className="bg-white rounded-2xl max-w-md w-full p-6 space-y-4 shadow-xl">
            <div className="flex items-center justify-between">
              <h3 className="text-sm font-bold text-slate-900">Refund · {refundPaymentTarget.receiptNumber}</h3>
              <button type="button" onClick={() => setRefundPaymentTarget(null)}>
                <X className="w-4 h-4 text-slate-400" />
              </button>
            </div>
            <input
              type="number"
              step="0.01"
              min="1"
              max={refundPaymentTarget.amountPaid - (refundPaymentTarget.refundAmount ?? 0)}
              required
              value={refundForm.refundAmount}
              onChange={(e) => setRefundForm({ ...refundForm, refundAmount: e.target.value })}
              className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs"
              placeholder="Refund Amount"
            />
            <input
              required
              value={refundForm.reason}
              onChange={(e) => setRefundForm({ ...refundForm, reason: e.target.value })}
              className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs"
              placeholder="Refund Reason (e.g. Excess Payment / Withdrawal)"
            />
            <div className="flex justify-end gap-2">
              <button type="button" onClick={() => setRefundPaymentTarget(null)} className="px-4 py-2 text-xs font-semibold text-slate-600">
                Cancel
              </button>
              <button disabled={submitting} type="submit" className="px-4 py-2 bg-rose-600 text-white rounded-xl text-xs font-bold">
                {submitting ? 'Refunding...' : 'Process Refund'}
              </button>
            </div>
          </form>
        </div>
      )}

      {/* Modal: Receipt Preview */}
      {receiptPreview && (
        <div className="fixed inset-0 z-50 bg-slate-900/50 flex items-center justify-center p-4">
          <div className="bg-white rounded-2xl max-w-lg w-full p-6 space-y-4 shadow-xl">
            <div className="flex items-center justify-between border-b border-slate-100 pb-3">
              <div>
                <div className="text-xs font-bold text-emerald-700 uppercase">Official Fee Receipt</div>
                <div className="text-base font-black text-slate-900 font-mono">{receiptPreview.receiptNumber}</div>
              </div>
              <button type="button" onClick={() => setReceiptPreview(null)}>
                <X className="w-4 h-4 text-slate-400" />
              </button>
            </div>
            <div className="grid grid-cols-2 gap-2 text-xs">
              <div><span className="text-slate-400">Student:</span> <strong>{receiptPreview.studentName}</strong></div>
              <div><span className="text-slate-400">Enrolment:</span> <strong className="font-mono">{receiptPreview.enrolmentNo}</strong></div>
              <div><span className="text-slate-400">Structure:</span> <strong>{receiptPreview.feeStructureName}</strong></div>
              <div><span className="text-slate-400">Mode:</span> <strong>{receiptPreview.paymentMode}</strong></div>
            </div>
            <div className="border-t border-slate-100 pt-3 space-y-1.5 text-xs">
              {receiptPreview.breakdown.map((b) => (
                <div key={b.id} className="flex justify-between">
                  <span className="text-slate-600">{b.feeHeadName}</span>
                  <span className="font-mono">{formatInr(b.amount)}</span>
                </div>
              ))}
              <div className="border-t border-slate-100 pt-2 flex justify-between font-bold text-emerald-700">
                <span>Paid This Receipt</span>
                <span className="font-mono">{formatInr(receiptPreview.amountPaidThisTransaction)}</span>
              </div>
              <div className="flex justify-between text-slate-600">
                <span>Remaining Balance</span>
                <span className="font-mono font-bold">{formatInr(receiptPreview.remainingBalance)}</span>
              </div>
            </div>
            <div className="flex justify-end gap-2 pt-2">
              <button
                onClick={() => handleDownloadPdf(receiptPreview.receiptNumber)}
                className="px-4 py-2 bg-emerald-600 text-white rounded-xl text-xs font-bold flex items-center gap-1.5"
              >
                <Download className="w-4 h-4" />
                <span>Download Official PDF</span>
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
