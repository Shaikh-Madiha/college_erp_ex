'use client';

import React, { useState, useEffect, useCallback } from 'react';
import {
  IndianRupee,
  Download,
  CreditCard,
  CheckCircle2,
  AlertTriangle,
  Receipt,
  CalendarClock,
  X,
} from 'lucide-react';
import apiClient from '@/lib/api';
import StatCard from '@/components/shared/StatCard';
import { getStoredUser } from '@/lib/auth';
import { StudentFeeDue, FeePayment, FeeInstallment, FeeReceipt } from '@/lib/types';

function formatInr(val?: number | null) {
  return `₹${Number(val ?? 0).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
}

export default function StudentFeesPage() {
  const [studentId, setStudentId] = useState<number | undefined>(undefined);
  const [dues, setDues] = useState<StudentFeeDue[]>([]);
  const [payments, setPayments] = useState<FeePayment[]>([]);
  const [loading, setLoading] = useState(true);
  const [banner, setBanner] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  const [payTarget, setPayTarget] = useState<StudentFeeDue | null>(null);
  const [payForm, setPayForm] = useState({
    amountPaid: '',
    paymentMode: 'UPI',
    transactionReference: '',
    remarks: '',
    idempotencyKey: '',
  });
  const [submitting, setSubmitting] = useState(false);

  const [installmentTarget, setInstallmentTarget] = useState<StudentFeeDue | null>(null);
  const [installments, setInstallments] = useState<FeeInstallment[]>([]);
  const [receiptPreview, setReceiptPreview] = useState<FeeReceipt | null>(null);

  const loadStudentFees = useCallback(async (sid: number) => {
    setLoading(true);
    try {
      const [duesRes, payRes] = await Promise.all([
        apiClient.get(`/api/v1/fees/dues/student/${sid}`).catch(() => null),
        apiClient.get(`/api/v1/fees/payments/student/${sid}`).catch(() => null),
      ]);
      setDues(duesRes?.data?.data || []);
      setPayments(payRes?.data?.data || []);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    const user = getStoredUser();
    if (user?.studentId) {
      setStudentId(user.studentId);
      loadStudentFees(user.studentId);
    } else {
      setLoading(false);
    }
  }, [loadStudentFees]);

  const showNotice = (type: 'success' | 'error', text: string) => {
    setBanner({ type, text });
    setTimeout(() => setBanner(null), 5000);
  };

  const openPayModal = (due: StudentFeeDue) => {
    setPayTarget(due);
    setPayForm({
      amountPaid: String(due.dueAmount),
      paymentMode: 'UPI',
      transactionReference: '',
      remarks: '',
      idempotencyKey: `STU-${due.id}-${Date.now()}`,
    });
  };

  const handlePaySubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!payTarget || !studentId) return;
    setSubmitting(true);
    try {
      await apiClient.post('/api/v1/fees/payments', {
        studentFeeDueId: payTarget.id,
        amountPaid: Number(payForm.amountPaid),
        paymentMode: payForm.paymentMode,
        transactionReference: payForm.transactionReference,
        remarks: payForm.remarks || undefined,
        idempotencyKey: payForm.idempotencyKey,
      });
      setPayTarget(null);
      showNotice('success', 'Payment submitted! Receipt generated and queued for accounts verification.');
      loadStudentFees(studentId);
    } catch (err: unknown) {
      const msg = (err as { response?: { data?: { message?: string } } })?.response?.data?.message || 'Payment submission failed';
      showNotice('error', msg);
    } finally {
      setSubmitting(false);
    }
  };

  const openInstallments = async (due: StudentFeeDue) => {
    setInstallmentTarget(due);
    try {
      const res = await apiClient.get(`/api/v1/fees/dues/${due.id}/installments`);
      setInstallments(res.data?.data || []);
    } catch {
      setInstallments([]);
    }
  };

  const handleViewReceipt = async (receiptNumber: string) => {
    try {
      const res = await apiClient.get(`/api/v1/fees/receipts/${receiptNumber}`);
      setReceiptPreview(res.data?.data || null);
    } catch {
      showNotice('error', 'Failed to load receipt details.');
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

  const totalFees = dues.reduce((acc, d) => acc + Number(d.totalAmount || 0), 0);
  const totalPaid = dues.reduce((acc, d) => acc + Number(d.paidAmount || 0), 0);
  const totalOutstanding = dues.reduce((acc, d) => acc + Number(d.dueAmount || 0), 0);

  return (
    <div className="space-y-6">
      <div>
        <div className="text-xs font-semibold text-emerald-600 uppercase tracking-wider">
          Student Billing & Receipts
        </div>
        <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight mt-0.5">
          My Fee Dues & Official Receipts
        </h1>
        <p className="text-xs text-slate-500 mt-1">
          View semester fee breakdowns, installment schedules, submit online payments, and download A4 PDF receipts.
        </p>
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

      <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
        <StatCard title="Total Billed" value={formatInr(totalFees)} subtitle={`${dues.length} semester due(s)`} icon={IndianRupee} color="sky" />
        <StatCard title="Total Paid" value={formatInr(totalPaid)} subtitle={`${payments.length} payment(s)`} icon={CheckCircle2} color="emerald" />
        <StatCard title="Outstanding Balance" value={formatInr(totalOutstanding)} subtitle={totalOutstanding > 0 ? 'Payment pending' : 'All dues cleared'} icon={CreditCard} color={totalOutstanding > 0 ? 'amber' : 'emerald'} />
      </div>

      {/* Dues List */}
      <div className="bg-white rounded-2xl border border-slate-200/80 shadow-xs overflow-hidden">
        <div className="p-4 border-b border-slate-100 bg-slate-50/50">
          <span className="text-xs font-bold text-slate-800 uppercase tracking-wider">Semester Fee Dues</span>
        </div>
        {loading ? (
          <div className="p-8 text-center text-xs text-slate-500">Loading your fee ledger...</div>
        ) : dues.length === 0 ? (
          <div className="p-8 text-center text-xs text-slate-500">No fee dues assigned to your account yet.</div>
        ) : (
          <div className="divide-y divide-slate-100">
            {dues.map((d) => (
              <div key={d.id} className="p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
                <div className="space-y-1">
                  <div className="flex items-center gap-2">
                    <span className="text-sm font-bold text-slate-900">{d.feeStructureName}</span>
                    <span
                      className={`px-2 py-0.5 rounded-full text-[10px] font-bold border ${
                        d.status === 'PAID'
                          ? 'bg-emerald-50 text-emerald-700 border-emerald-200'
                          : d.status === 'OVERDUE'
                          ? 'bg-rose-50 text-rose-700 border-rose-200'
                          : 'bg-amber-50 text-amber-700 border-amber-200'
                      }`}
                    >
                      {d.status}
                    </span>
                  </div>
                  <div className="text-xs text-slate-500">
                    Semester {d.semesterNumber} · {d.academicYearName} {d.dueDate ? `· Due ${d.dueDate}` : ''}
                  </div>
                  <div className="text-[11px] text-slate-500 font-mono">
                    Gross: {formatInr(d.totalAmount)} · Paid: {formatInr(d.paidAmount)} · Balance: <strong className="text-slate-900">{formatInr(d.dueAmount)}</strong>
                  </div>
                </div>

                <div className="flex items-center gap-2">
                  {d.installmentPlan && d.installmentPlan !== 'FULL' && (
                    <button
                      onClick={() => openInstallments(d)}
                      className="px-3 py-2 rounded-xl bg-indigo-50 hover:bg-indigo-100 text-indigo-700 text-xs font-bold flex items-center gap-1.5"
                    >
                      <CalendarClock className="w-3.5 h-3.5" />
                      <span>Installments</span>
                    </button>
                  )}
                  {d.dueAmount > 0 && (
                    <button
                      onClick={() => openPayModal(d)}
                      className="px-4 py-2 rounded-xl bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-bold shadow-sm shadow-emerald-600/20 flex items-center gap-1.5"
                    >
                      <CreditCard className="w-3.5 h-3.5" />
                      <span>Submit payment details</span>
                    </button>
                  )}
                </div>
              </div>
            ))}
          </div>
        )}
      </div>

      {/* Payment History */}
      <div className="bg-white rounded-2xl border border-slate-200/80 shadow-xs overflow-hidden">
        <div className="p-4 border-b border-slate-100 bg-slate-50/50">
          <span className="text-xs font-bold text-slate-800 uppercase tracking-wider">Payment History & Receipts</span>
        </div>
        {payments.length === 0 ? (
          <div className="p-8 text-center text-xs text-slate-500">No payments recorded yet.</div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs text-slate-600">
              <thead className="bg-slate-50 text-[11px] font-semibold text-slate-500 uppercase tracking-wider border-b border-slate-100">
                <tr>
                  <th className="px-4 py-3">Receipt No</th>
                  <th className="px-4 py-3">Mode / Reference</th>
                  <th className="px-4 py-3">Amount</th>
                  <th className="px-4 py-3">Verification</th>
                  <th className="px-4 py-3">Status</th>
                  <th className="px-4 py-3 text-right">Receipts</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {payments.map((p) => (
                  <tr key={p.id}>
                    <td className="px-4 py-3 font-mono font-bold text-slate-900">{p.receiptNumber}</td>
                    <td className="px-4 py-3">
                      <span className="font-semibold">{p.paymentMode}</span>
                      {p.transactionReference && <div className="text-[11px] font-mono text-slate-400">{p.transactionReference}</div>}
                    </td>
                    <td className="px-4 py-3 font-mono font-bold text-emerald-700">{formatInr(p.amountPaid)}</td>
                    <td className="px-4 py-3 text-[11px] font-semibold">{p.verifiedStatus || 'VERIFIED'}</td>
                    <td className="px-4 py-3 text-[11px] font-bold">{p.status}</td>
                    <td className="px-4 py-3 text-right space-x-1.5">
                      <button
                        onClick={() => handleViewReceipt(p.receiptNumber)}
                        className="px-2.5 py-1 rounded-lg bg-slate-100 hover:bg-slate-200 text-slate-700 text-[11px] font-semibold inline-flex items-center gap-1"
                      >
                        <Receipt className="w-3 h-3" />
                        <span>View</span>
                      </button>
                      <button
                        onClick={() => handleDownloadPdf(p.receiptNumber)}
                        className="px-2.5 py-1 rounded-lg bg-emerald-50 hover:bg-emerald-100 text-emerald-700 text-[11px] font-bold inline-flex items-center gap-1"
                      >
                        <Download className="w-3 h-3" />
                        <span>PDF</span>
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {/* Pay Online Modal */}
      {payTarget && (
        <div className="fixed inset-0 z-50 bg-slate-900/60 backdrop-blur-xs flex items-center justify-center p-4">
          <form onSubmit={handlePaySubmit} className="bg-white rounded-2xl max-w-md w-full overflow-hidden shadow-2xl border border-slate-200">
            <div className="p-5 bg-gradient-to-r from-emerald-700 to-teal-700 text-white flex items-center justify-between">
              <div>
                <div className="text-[10px] font-mono uppercase tracking-wider text-emerald-100">
                  Payment details for verification
                </div>
                <h3 className="text-sm font-extrabold mt-0.5">{payTarget.feeStructureName}</h3>
              </div>
              <button type="button" onClick={() => setPayTarget(null)} className="text-emerald-100 hover:text-white">
                <X className="w-4 h-4" />
              </button>
            </div>

            <div className="p-5 space-y-4">
              <div className="p-3 rounded-xl bg-emerald-50 border border-emerald-200 flex items-center justify-between text-xs">
                <span className="text-emerald-800 font-semibold">Remaining Balance</span>
                <span className="font-mono font-black text-emerald-900 text-sm">{formatInr(payTarget.dueAmount)}</span>
              </div>

              <div>
                <label className="block text-[11px] font-bold text-slate-600 uppercase mb-1">Amount to Pay (₹)</label>
                <input
                  type="number"
                  step="0.01"
                  min="1"
                  max={payTarget.dueAmount}
                  required
                  value={payForm.amountPaid}
                  onChange={(e) => setPayForm({ ...payForm, amountPaid: e.target.value })}
                  className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs font-mono font-bold"
                  placeholder="Amount"
                />
              </div>

              <div>
                <label className="block text-[11px] font-bold text-slate-600 uppercase mb-1.5">Payment Method</label>
                <div className="grid grid-cols-2 sm:grid-cols-3 gap-2">
                  {[
                    { id: 'UPI', label: 'UPI' },
                    { id: 'CARD', label: 'Card' },
                    { id: 'NET_BANKING', label: 'Net Banking' },
                    { id: 'BANK_TRANSFER', label: 'NEFT / IMPS' },
                    { id: 'ONLINE', label: 'Online' },
                  ].map((mode) => (
                    <button
                      key={mode.id}
                      type="button"
                      onClick={() => setPayForm({ ...payForm, paymentMode: mode.id })}
                      className={`px-3 py-2 rounded-xl text-xs font-bold border transition-all ${
                        payForm.paymentMode === mode.id
                          ? 'bg-emerald-600 text-white border-emerald-600 shadow-xs'
                          : 'bg-white text-slate-700 border-slate-200 hover:bg-slate-50'
                      }`}
                    >
                      {mode.label}
                    </button>
                  ))}
                </div>
              </div>

              <div>
                <div className="flex items-center justify-between mb-1">
                  <label className="text-[11px] font-bold text-slate-600 uppercase">Transaction / UTR Reference</label>
                </div>
                <input
                  required
                  placeholder="Enter your actual transaction reference"
                  value={payForm.transactionReference}
                  onChange={(e) => setPayForm({ ...payForm, transactionReference: e.target.value })}
                  className="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-xl text-xs font-mono"
                />
                <p className="text-[10px] text-slate-500 mt-1">
                  Submit the reference from your completed payment for account verification. This form does not process a payment. For <strong>Cash / Demand Draft</strong>, pay at the Accounts Counter.
                </p>
              </div>

              <div className="flex justify-end gap-2 pt-2 border-t border-slate-100">
                <button type="button" onClick={() => setPayTarget(null)} className="px-4 py-2 text-xs font-semibold text-slate-600 hover:bg-slate-100 rounded-xl">
                  Cancel
                </button>
                <button disabled={submitting} type="submit" className="px-4 py-2 bg-emerald-600 hover:bg-emerald-700 disabled:opacity-50 text-white rounded-xl text-xs font-bold shadow-sm">
                  {submitting ? 'Submitting...' : 'Submit for verification'}
                </button>
              </div>
            </div>
          </form>
        </div>
      )}

      {/* Installments Modal */}
      {installmentTarget && (
        <div className="fixed inset-0 z-50 bg-slate-900/50 flex items-center justify-center p-4">
          <div className="bg-white rounded-2xl max-w-md w-full p-6 space-y-3 shadow-xl">
            <div className="flex items-center justify-between">
              <h3 className="text-sm font-bold text-slate-900">Installment Plan · {installmentTarget.feeStructureName}</h3>
              <button type="button" onClick={() => setInstallmentTarget(null)}>
                <X className="w-4 h-4 text-slate-400" />
              </button>
            </div>
            {installments.map((inst) => (
              <div key={inst.id} className="p-3 rounded-xl bg-slate-50 border border-slate-200 flex items-center justify-between text-xs">
                <div>
                  <div className="font-bold">Installment #{inst.installmentNumber}</div>
                  <div className="text-[11px] text-slate-500">Due: {inst.dueDate}</div>
                </div>
                <div className="text-right font-mono">
                  <div className="font-bold">{formatInr(inst.amount)}</div>
                  <div className="text-[10px] text-emerald-700">{inst.status}</div>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Receipt Preview */}
      {receiptPreview && (
        <div className="fixed inset-0 z-50 bg-slate-900/50 flex items-center justify-center p-4">
          <div className="bg-white rounded-2xl max-w-lg w-full p-6 space-y-4 shadow-xl">
            <div className="flex items-center justify-between border-b border-slate-100 pb-3">
              <div>
                <div className="text-xs font-bold text-emerald-700 uppercase">{receiptPreview.collegeName}</div>
                <div className="text-base font-black font-mono text-slate-900">{receiptPreview.receiptNumber}</div>
              </div>
              <button type="button" onClick={() => setReceiptPreview(null)}>
                <X className="w-4 h-4 text-slate-400" />
              </button>
            </div>
            <div className="space-y-1.5 text-xs">
              {receiptPreview.breakdown.map((b) => (
                <div key={b.id} className="flex justify-between">
                  <span>{b.feeHeadName}</span>
                  <span className="font-mono">{formatInr(b.amount)}</span>
                </div>
              ))}
              <div className="border-t border-slate-100 pt-2 flex justify-between font-bold text-emerald-700">
                <span>Amount Paid</span>
                <span className="font-mono">{formatInr(receiptPreview.amountPaidThisTransaction)}</span>
              </div>
              <div className="flex justify-between text-slate-600">
                <span>Remaining Balance</span>
                <span className="font-mono font-bold">{formatInr(receiptPreview.remainingBalance)}</span>
              </div>
            </div>
            <div className="flex justify-end">
              <button
                onClick={() => handleDownloadPdf(receiptPreview.receiptNumber)}
                className="px-4 py-2 bg-emerald-600 text-white rounded-xl text-xs font-bold flex items-center gap-1.5"
              >
                <Download className="w-4 h-4" />
                <span>Download PDF Receipt</span>
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
