'use client';

import React, { useState, useEffect } from 'react';
import { School } from 'lucide-react';
import apiClient from '@/lib/api';
import DataTable, { Column } from '@/components/shared/DataTable';
import { Student } from '@/lib/types';
import { getStoredUser } from '@/lib/auth';

export default function FacultyClassesPage() {
  const [students, setStudents] = useState<Student[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const user = getStoredUser();
    apiClient
      .get('/api/v1/students', { params: user?.collegeId ? { collegeId: user.collegeId } : {} })
      .then((res) => {
        if (res.data?.data && Array.isArray(res.data.data)) {
          setStudents(res.data.data);
        } else if (res.data?.data?.content && Array.isArray(res.data.data.content)) {
          setStudents(res.data.data.content);
        } else {
          setStudents([]);
        }
      })
      .catch(() => setStudents([]))
      .finally(() => setLoading(false));
  }, []);

  const columns: Column<Student>[] = [
    {
      header: 'Student Name & Enrolment',
      accessor: (row) => (
        <div className="flex items-center gap-2.5">
          <div className="w-8 h-8 rounded-lg bg-amber-50 text-amber-700 flex items-center justify-center font-bold text-xs">
            {row.firstName?.[0] || 'S'}
          </div>
          <div>
            <div className="font-bold text-slate-900">{row.firstName} {row.lastName}</div>
            <div className="text-[11px] font-mono text-slate-500">{row.enrolmentNo}</div>
          </div>
        </div>
      ),
    },
    {
      header: 'University Roll',
      accessor: (row) => (
        <span className="font-mono text-xs font-bold px-2 py-0.5 rounded bg-slate-100 text-slate-800">
          {row.rollNumber || '—'}
        </span>
      ),
    },
    {
      header: 'Institutional Email',
      accessor: (row) => (
        <span className="font-mono text-xs text-slate-600">{row.email}</span>
      ),
    },
    {
      header: 'Semester & Section',
      accessor: (row) => (
        <span className="text-xs text-slate-700 font-medium">
          Sem {row.currentSemester} {row.sectionName ? `· ${row.sectionName}` : ''}
        </span>
      ),
    },
    {
      header: 'Status',
      accessor: (row) => (
        <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-[10px] font-bold bg-emerald-50 text-emerald-700 border border-emerald-200">
          <span className="w-1.5 h-1.5 rounded-full bg-emerald-500"></span>
          {row.status}
        </span>
      ),
    },
  ];

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
        <div>
          <div className="text-xs font-semibold text-amber-600 uppercase tracking-wider">
            Class Cohort Roster
          </div>
          <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight mt-0.5">
            Enrolled Students Roster
          </h1>
          <p className="text-xs text-slate-500 mt-1">
            Student roster for your assigned classes.
          </p>
        </div>
      </div>

      <div className="p-4 bg-white rounded-2xl border border-slate-200/80 shadow-xs flex items-center justify-between">
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-xl bg-amber-50 text-amber-700 flex items-center justify-center font-bold">
            <School className="w-5 h-5" />
          </div>
          <div>
            <div className="text-xs font-bold text-slate-900">Institutional Student Directory</div>
            <div className="text-[11px] text-slate-500">Current class roster</div>
          </div>
        </div>

        <div className="text-right">
          <div className="text-xs font-bold text-slate-800">{students.length} Student(s) Enrolled</div>
        </div>
      </div>

      <DataTable
        columns={columns}
        data={students}
        loading={loading}
        searchPlaceholder="Filter students by name, roll, or enrolment..."
        emptyMessage="No students registered in this institution yet."
      />
    </div>
  );
}
