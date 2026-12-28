'use client';

import React, { useState, useEffect, useCallback, useMemo } from 'react';
import {
  Building2,
  PlusCircle,
  CheckCircle2,
  X,
  AlertCircle,
  Pencil,
  Trash2,
  School,
  Landmark,
} from 'lucide-react';
import apiClient from '@/lib/api';
import DataTable, { Column } from '@/components/shared/DataTable';
import ConfirmDialog from '@/components/shared/ConfirmDialog';
import {
  College,
  InstitutionType,
  Tenant,
  University,
  UniversityType,
} from '@/lib/types';

type ActiveTab = 'universities' | 'colleges' | 'tenants';

const UNIVERSITY_TYPES: { value: UniversityType; label: string }[] = [
  { value: 'STATE', label: 'State Public University' },
  { value: 'CENTRAL', label: 'Central University' },
  { value: 'PRIVATE', label: 'State Private University' },
  { value: 'DEEMED', label: 'Deemed University' },
];

const INSTITUTION_TYPES: { value: InstitutionType; label: string }[] = [
  { value: 'GOVERNMENT', label: 'Government' },
  { value: 'PRIVATE', label: 'Private' },
  { value: 'CONSTITUENT', label: 'Constituent' },
  { value: 'GRANT_IN_AID', label: 'Grant-in-Aid' },
];

const STATUS_OPTIONS = ['ACTIVE', 'INACTIVE', 'PENDING'];

const EMPTY_UNIVERSITY_FORM = {
  universityCode: '',
  universityName: '',
  state: 'Gujarat',
  district: '',
  universityType: 'STATE' as UniversityType,
  website: '',
  sourceUrl: '',
  isActive: true,
};

const EMPTY_COLLEGE_FORM = {
  code: '',
  name: '',
  tenantId: 'default',
  universityId: '',
  district: '',
  city: '',
  institutionType: '' as '' | InstitutionType,
  status: 'ACTIVE',
  address: '',
  email: '',
  phone: '',
  website: '',
  sourceUrl: '',
};

const EMPTY_TENANT_FORM = {
  name: '',
  tenantId: '',
};

export default function TenantsPage() {
  const [activeTab, setActiveTab] = useState<ActiveTab>('colleges');
  const [universities, setUniversities] = useState<University[]>([]);
  const [tenants, setTenants] = useState<Tenant[]>([]);
  const [colleges, setColleges] = useState<College[]>([]);
  const [loading, setLoading] = useState(true);

  // Filters - Universities tab
  const [uniTypeFilter, setUniTypeFilter] = useState<string>('');
  const [uniDistrictFilter, setUniDistrictFilter] = useState<string>('');

  // Filters - Colleges tab
  const [collegeUniFilter, setCollegeUniFilter] = useState<string>('');
  const [collegeDistrictFilter, setCollegeDistrictFilter] = useState<string>('');
  const [collegeTypeFilter, setCollegeTypeFilter] = useState<string>('');
  const [collegeStatusFilter, setCollegeStatusFilter] = useState<string>('');

  // University modal state
  const [universityModalOpen, setUniversityModalOpen] = useState(false);
  const [editingUniversity, setEditingUniversity] = useState<University | null>(null);
  const [deletingUniversity, setDeletingUniversity] = useState<University | null>(null);
  const [universityForm, setUniversityForm] = useState(EMPTY_UNIVERSITY_FORM);

  // Tenant modal state
  const [tenantModalOpen, setTenantModalOpen] = useState(false);
  const [editingTenant, setEditingTenant] = useState<Tenant | null>(null);
  const [deletingTenant, setDeletingTenant] = useState<Tenant | null>(null);
  const [tenantForm, setTenantForm] = useState(EMPTY_TENANT_FORM);

  // College / Institute modal state
  const [collegeModalOpen, setCollegeModalOpen] = useState(false);
  const [editingCollege, setEditingCollege] = useState<College | null>(null);
  const [deletingCollege, setDeletingCollege] = useState<College | null>(null);
  const [collegeForm, setCollegeForm] = useState(EMPTY_COLLEGE_FORM);

  const [saving, setSaving] = useState(false);
  const [modalMsg, setModalMsg] = useState<{ type: 'success' | 'error'; text: string } | null>(null);
  const [statusMsg, setStatusMsg] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  const fetchAll = useCallback(async () => {
    setLoading(true);
    try {
      const [universitiesRes, tenantsRes, collegesRes] = await Promise.all([
        apiClient.get('/api/v1/universities').catch(() => null),
        apiClient.get('/api/v1/tenants').catch(() => null),
        apiClient.get('/api/v1/colleges').catch(() => null),
      ]);
      if (Array.isArray(universitiesRes?.data?.data)) setUniversities(universitiesRes.data.data);
      if (Array.isArray(tenantsRes?.data?.data)) setTenants(tenantsRes.data.data);
      if (Array.isArray(collegesRes?.data?.data)) setColleges(collegesRes.data.data);
    } catch {
      setStatusMsg({ type: 'error', text: 'Could not load universities, institutions, or tenants.' });
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void fetchAll();
  }, [fetchAll]);

  // Distinct filter options
  const universityDistricts = useMemo(
    () => Array.from(new Set(universities.map((u) => u.district).filter(Boolean))).sort(),
    [universities]
  );

  const collegeDistricts = useMemo(
    () => Array.from(new Set(colleges.map((c) => c.district).filter(Boolean) as string[])).sort(),
    [colleges]
  );

  // Filtered rows
  const filteredUniversities = useMemo(
    () =>
      universities.filter((u) => {
        if (uniTypeFilter && u.universityType !== uniTypeFilter) return false;
        if (uniDistrictFilter && u.district !== uniDistrictFilter) return false;
        return true;
      }),
    [universities, uniTypeFilter, uniDistrictFilter]
  );

  const filteredColleges = useMemo(
    () =>
      colleges.filter((c) => {
        if (collegeUniFilter === 'UNAFFILIATED' && c.universityId != null) return false;
        if (
          collegeUniFilter &&
          collegeUniFilter !== 'UNAFFILIATED' &&
          c.universityId !== Number(collegeUniFilter)
        ) {
          return false;
        }
        if (collegeDistrictFilter && c.district !== collegeDistrictFilter) return false;
        if (collegeTypeFilter && c.institutionType !== collegeTypeFilter) return false;
        if (collegeStatusFilter && (c.status || 'ACTIVE') !== collegeStatusFilter) return false;
        return true;
      }),
    [colleges, collegeUniFilter, collegeDistrictFilter, collegeTypeFilter, collegeStatusFilter]
  );

  // --- University Handlers ---
  const openCreateUniversity = () => {
    setEditingUniversity(null);
    setUniversityForm(EMPTY_UNIVERSITY_FORM);
    setModalMsg(null);
    setUniversityModalOpen(true);
  };

  const openEditUniversity = (row: University) => {
    setEditingUniversity(row);
    setUniversityForm({
      universityCode: row.universityCode || '',
      universityName: row.universityName || '',
      state: row.state || 'Gujarat',
      district: row.district || '',
      universityType: row.universityType || 'STATE',
      website: row.website || '',
      sourceUrl: row.sourceUrl || '',
      isActive: row.isActive ?? true,
    });
    setModalMsg(null);
    setUniversityModalOpen(true);
  };

  const handleSaveUniversity = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    setModalMsg(null);
    try {
      const payload = {
        universityCode: universityForm.universityCode.toUpperCase().trim(),
        universityName: universityForm.universityName.trim(),
        state: universityForm.state.trim() || 'Gujarat',
        district: universityForm.district.trim(),
        universityType: universityForm.universityType,
        website: universityForm.website.trim() || undefined,
        sourceUrl: universityForm.sourceUrl.trim() || undefined,
        isActive: universityForm.isActive,
      };
      const res = editingUniversity?.publicId
        ? await apiClient.put(`/api/v1/universities/${editingUniversity.publicId}`, payload)
        : await apiClient.post('/api/v1/universities', payload);

      if (!res.data?.success) throw new Error(res.data?.message || 'University save failed');
      setStatusMsg({
        type: 'success',
        text: editingUniversity
          ? `University "${payload.universityName}" (${payload.universityCode}) updated.`
          : `University "${payload.universityName}" (${payload.universityCode}) added.`,
      });
      setUniversityModalOpen(false);
      setEditingUniversity(null);
      setUniversityForm(EMPTY_UNIVERSITY_FORM);
      await fetchAll();
    } catch (err: any) {
      setModalMsg({
        type: 'error',
        text: err.response?.data?.message || err.message || 'Failed to save university',
      });
    } finally {
      setSaving(false);
    }
  };

  const handleDeactivateUniversityConfirm = async () => {
    if (!deletingUniversity?.publicId) return;
    const target = deletingUniversity;
    setDeletingUniversity(null);
    setStatusMsg(null);
    try {
      await apiClient.delete(`/api/v1/universities/${target.publicId}`);
      setStatusMsg({
        type: 'success',
        text: `University "${target.universityName}" (${target.universityCode}) marked inactive.`,
      });
      await fetchAll();
    } catch (err: any) {
      setStatusMsg({
        type: 'error',
        text: err.response?.data?.message || 'Failed to deactivate university.',
      });
    }
  };

  // --- Tenant Handlers ---
  const openCreateTenant = () => {
    setEditingTenant(null);
    setTenantForm(EMPTY_TENANT_FORM);
    setModalMsg(null);
    setTenantModalOpen(true);
  };

  const openEditTenant = (row: Tenant) => {
    setEditingTenant(row);
    setTenantForm({ tenantId: row.tenantId, name: row.name || '' });
    setModalMsg(null);
    setTenantModalOpen(true);
  };

  const handleSaveTenant = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    setModalMsg(null);
    try {
      const res = editingTenant
        ? await apiClient.put(`/api/v1/tenants/${encodeURIComponent(editingTenant.tenantId)}`, {
            name: tenantForm.name.trim(),
          })
        : await apiClient.post('/api/v1/tenants', {
            tenantId: tenantForm.tenantId.toLowerCase().trim(),
            name: tenantForm.name.trim(),
          });

      if (!res.data?.success) throw new Error(res.data?.message || 'Tenant save failed');
      setStatusMsg({
        type: 'success',
        text: editingTenant
          ? `Tenant "${tenantForm.name}" updated.`
          : `Tenant "${tenantForm.name}" and its institution record were created.`,
      });
      setTenantModalOpen(false);
      setEditingTenant(null);
      setTenantForm(EMPTY_TENANT_FORM);
      await fetchAll();
    } catch (err: any) {
      setModalMsg({ type: 'error', text: err.response?.data?.message || err.message || 'Failed to save tenant' });
    } finally {
      setSaving(false);
    }
  };

  const handleDeleteTenantConfirm = async () => {
    if (!deletingTenant) return;
    const target = deletingTenant;
    setDeletingTenant(null);
    setStatusMsg(null);
    try {
      const res = await apiClient.delete(`/api/v1/tenants/${encodeURIComponent(target.tenantId)}`);
      setStatusMsg({ type: 'success', text: res.data?.message || `Tenant "${target.tenantId}" removed.` });
      await fetchAll();
    } catch (err: any) {
      setStatusMsg({ type: 'error', text: err.response?.data?.message || 'Failed to remove tenant.' });
    }
  };

  // --- Institute / College Handlers ---
  const openCreateCollege = () => {
    setEditingCollege(null);
    setCollegeForm({
      ...EMPTY_COLLEGE_FORM,
      tenantId: tenants.find((t) => t.tenantId === 'default')?.tenantId || tenants[0]?.tenantId || 'default',
    });
    setModalMsg(null);
    setCollegeModalOpen(true);
  };

  const openEditCollege = (row: College) => {
    setEditingCollege(row);
    setCollegeForm({
      code: row.code || '',
      name: row.name || '',
      tenantId: row.tenantId || 'default',
      universityId: row.universityId != null ? String(row.universityId) : '',
      district: row.district || '',
      city: row.city || '',
      institutionType: (row.institutionType as InstitutionType) || '',
      status: row.status || 'ACTIVE',
      address: row.address || '',
      email: row.email || row.contactEmail || '',
      phone: row.phone || row.contactPhone || '',
      website: row.website || '',
      sourceUrl: row.sourceUrl || '',
    });
    setModalMsg(null);
    setCollegeModalOpen(true);
  };

  const handleSaveCollege = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    setModalMsg(null);
    try {
      const payload = {
        code: collegeForm.code.toUpperCase().trim(),
        name: collegeForm.name.trim(),
        tenantId: collegeForm.tenantId.trim() || 'default',
        universityId: collegeForm.universityId ? Number(collegeForm.universityId) : null,
        district: collegeForm.district.trim() || undefined,
        city: collegeForm.city.trim() || undefined,
        institutionType: collegeForm.institutionType || undefined,
        status: collegeForm.status || 'ACTIVE',
        address: collegeForm.address.trim() || undefined,
        email: collegeForm.email.trim() || undefined,
        phone: collegeForm.phone.trim() || undefined,
        website: collegeForm.website.trim() || undefined,
        sourceUrl: collegeForm.sourceUrl.trim() || undefined,
      };
      const res = editingCollege?.publicId
        ? await apiClient.put(`/api/v1/colleges/${editingCollege.publicId}`, payload)
        : await apiClient.post('/api/v1/colleges', payload);

      if (!res.data?.success) throw new Error(res.data?.message || 'Institute save failed');
      setStatusMsg({
        type: 'success',
        text: editingCollege
          ? `Institute "${payload.name}" (${payload.code}) updated.`
          : `Institute "${payload.name}" (${payload.code}) created.`,
      });
      setCollegeModalOpen(false);
      setEditingCollege(null);
      setCollegeForm(EMPTY_COLLEGE_FORM);
      await fetchAll();
    } catch (err: any) {
      setModalMsg({ type: 'error', text: err.response?.data?.message || err.message || 'Failed to save institute' });
    } finally {
      setSaving(false);
    }
  };

  const handleDeleteCollegeConfirm = async () => {
    if (!deletingCollege?.publicId) return;
    const target = deletingCollege;
    setDeletingCollege(null);
    setStatusMsg(null);
    try {
      await apiClient.delete(`/api/v1/colleges/${target.publicId}`);
      setStatusMsg({ type: 'success', text: `Institute "${target.name}" (${target.code}) removed.` });
      await fetchAll();
    } catch (err: any) {
      setStatusMsg({ type: 'error', text: err.response?.data?.message || 'Failed to delete institute.' });
    }
  };

  const universityColumns: Column<University>[] = [
    {
      header: 'University',
      accessor: (row) => (
        <div className="flex items-center gap-2.5">
          <div className="w-9 h-9 rounded-xl bg-sky-50 text-sky-700 flex items-center justify-center font-bold text-xs font-mono">
            {row.universityCode.slice(0, 3)}
          </div>
          <div>
            <div className="font-bold text-slate-900">{row.universityName}</div>
            <div className="text-[11px] font-mono text-slate-500">
              Code: {row.universityCode} · {row.district}, {row.state}
            </div>
          </div>
        </div>
      ),
    },
    {
      header: 'Type',
      accessor: (row) => (
        <span className="px-2 py-0.5 rounded-full text-[10px] font-bold bg-indigo-50 text-indigo-700 border border-indigo-200">
          {row.universityType}
        </span>
      ),
    },
    {
      header: 'Affiliated Institutes',
      accessor: (row) => (
        <button
          type="button"
          onClick={() => {
            setCollegeUniFilter(String(row.id));
            setActiveTab('colleges');
          }}
          className="font-mono text-xs font-bold text-purple-700 hover:underline"
        >
          {row.collegesCount ?? 0} view &rarr;
        </button>
      ),
    },
    {
      header: 'Website',
      accessor: (row) =>
        row.website ? (
          <a
            href={row.website}
            target="_blank"
            rel="noopener noreferrer"
            className="text-xs font-mono text-sky-700 hover:underline truncate block max-w-[200px]"
          >
            {row.website.replace(/^https?:\/\//, '')}
          </a>
        ) : (
          <span className="text-xs text-slate-400">—</span>
        ),
    },
    {
      header: 'Status',
      accessor: (row) => (
        <span
          className={`inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-[11px] font-semibold border ${
            row.isActive
              ? 'bg-emerald-50 text-emerald-700 border-emerald-200'
              : 'bg-slate-100 text-slate-600 border-slate-200'
          }`}
        >
          <span className="w-1.5 h-1.5 rounded-full bg-current"></span>
          {row.isActive ? 'ACTIVE' : 'INACTIVE'}
        </span>
      ),
    },
  ];

  const collegeColumns: Column<College>[] = [
    {
      header: 'Institute / College',
      accessor: (row) => (
        <div className="flex items-center gap-2.5">
          <div className="w-9 h-9 rounded-xl bg-purple-50 text-purple-700 flex items-center justify-center font-bold text-sm">
            {row.name?.[0] || 'C'}
          </div>
          <div>
            <div className="font-bold text-slate-900">{row.name}</div>
            <div className="text-[11px] font-mono text-slate-500">
              Code: {row.code}
              {row.city || row.district ? ` · ${[row.city, row.district].filter(Boolean).join(', ')}` : ''}
            </div>
          </div>
        </div>
      ),
    },
    {
      header: 'University Affiliation',
      accessor: (row) =>
        row.universityName ? (
          <div>
            <div className="text-xs font-semibold text-slate-800">{row.universityName}</div>
            <div className="text-[11px] font-mono text-sky-700">{row.universityCode}</div>
          </div>
        ) : (
          <span className="text-[11px] text-slate-400 italic">Unaffiliated</span>
        ),
    },
    {
      header: 'Type / Status',
      accessor: (row) => (
        <div className="flex flex-col items-start gap-1">
          {row.institutionType && (
            <span className="px-2 py-0.5 rounded text-[10px] font-bold bg-amber-50 text-amber-800 border border-amber-200">
              {row.institutionType}
            </span>
          )}
          <span className="px-2 py-0.5 rounded-full text-[10px] font-bold bg-emerald-50 text-emerald-700 border border-emerald-200">
            {row.status || 'ACTIVE'}
          </span>
        </div>
      ),
    },
    {
      header: 'Tenant',
      accessor: (row) => (
        <span className="font-mono text-sky-700 bg-sky-50 px-2 py-0.5 rounded text-[11px] font-medium border border-sky-100">
          {row.tenantId || 'default'}
        </span>
      ),
    },
  ];

  const tenantColumns: Column<Tenant>[] = [
    {
      header: 'Tenant Name',
      accessor: (row) => (
        <div className="flex items-center gap-2.5">
          <div className="w-9 h-9 rounded-xl bg-indigo-50 text-indigo-700 flex items-center justify-center font-bold text-sm">
            {row.name?.[0] || 'T'}
          </div>
          <div>
            <div className="font-bold text-slate-900">{row.name}</div>
            <div className="text-[11px] font-mono text-slate-500">ID: {row.tenantId}</div>
          </div>
        </div>
      ),
    },
    {
      header: 'Tenant Identifier',
      accessor: (row) => (
        <span className="font-mono text-sky-700 bg-sky-50 px-2 py-0.5 rounded text-[11px] font-medium border border-sky-100">
          {row.tenantId}
        </span>
      ),
    },
    {
      header: 'Active Institutes',
      accessor: (row) => (
        <span className="font-mono text-xs font-bold text-slate-700">
          {row.collegesCount ?? (row.collegeId ? 1 : 0)}
        </span>
      ),
    },
    {
      header: 'Status',
      accessor: (row) => (
        <span
          className={`inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-[11px] font-semibold border ${
            row.status === 'ACTIVE'
              ? 'bg-emerald-50 text-emerald-700 border-emerald-200'
              : 'bg-slate-100 text-slate-600 border-slate-200'
          }`}
        >
          <span className="w-1.5 h-1.5 rounded-full bg-current"></span>
          {row.status}
        </span>
      ),
    },
    {
      header: 'Created On',
      accessor: (row) => (
        <span className="text-slate-500 font-mono text-[11px]">
          {row.createdAt ? new Date(row.createdAt).toLocaleDateString() : '—'}
        </span>
      ),
    },
  ];

  const primaryActionLabel =
    activeTab === 'universities'
      ? 'Add University'
      : activeTab === 'colleges'
        ? 'Add Institute'
        : 'Provision New Tenant';

  const handlePrimaryAction = () => {
    if (activeTab === 'universities') openCreateUniversity();
    else if (activeTab === 'colleges') openCreateCollege();
    else openCreateTenant();
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
        <div>
          <div className="text-xs font-semibold text-purple-600 uppercase tracking-wider">
            Super Admin Controls
          </div>
          <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight mt-0.5">
            Universities, Institutes &amp; Tenants
          </h1>
          <p className="text-xs text-slate-500 mt-1">
            Manage global university master data, affiliated institutes, and multi-tenant ownership separately.
          </p>
        </div>

        <button
          onClick={handlePrimaryAction}
          className="px-4 py-2 bg-purple-600 hover:bg-purple-700 text-white rounded-xl text-xs font-bold shadow-sm shadow-purple-600/20 flex items-center gap-1.5 transition-all"
        >
          <PlusCircle className="w-4 h-4" />
          <span>{primaryActionLabel}</span>
        </button>
      </div>

      {/* Tabs */}
      <div className="flex flex-wrap items-center gap-2 border-b border-slate-200 pb-2">
        <button
          type="button"
          onClick={() => setActiveTab('universities')}
          className={`px-3.5 py-2 rounded-xl text-xs font-bold flex items-center gap-1.5 transition-all ${
            activeTab === 'universities'
              ? 'bg-purple-600 text-white shadow-sm'
              : 'bg-white border border-slate-200 text-slate-600 hover:bg-slate-50'
          }`}
        >
          <Landmark className="w-3.5 h-3.5" />
          <span>Universities ({universities.length})</span>
        </button>
        <button
          type="button"
          onClick={() => setActiveTab('colleges')}
          className={`px-3.5 py-2 rounded-xl text-xs font-bold flex items-center gap-1.5 transition-all ${
            activeTab === 'colleges'
              ? 'bg-purple-600 text-white shadow-sm'
              : 'bg-white border border-slate-200 text-slate-600 hover:bg-slate-50'
          }`}
        >
          <School className="w-3.5 h-3.5" />
          <span>Institutes / Colleges ({colleges.length})</span>
        </button>
        <button
          type="button"
          onClick={() => setActiveTab('tenants')}
          className={`px-3.5 py-2 rounded-xl text-xs font-bold flex items-center gap-1.5 transition-all ${
            activeTab === 'tenants'
              ? 'bg-purple-600 text-white shadow-sm'
              : 'bg-white border border-slate-200 text-slate-600 hover:bg-slate-50'
          }`}
        >
          <Building2 className="w-3.5 h-3.5" />
          <span>Tenants ({tenants.length})</span>
        </button>
      </div>

      {statusMsg && (
        <div
          className={`rounded-xl border px-4 py-3 text-xs flex items-center justify-between ${
            statusMsg.type === 'error'
              ? 'border-rose-200 bg-rose-50 text-rose-800'
              : 'border-emerald-200 bg-emerald-50 text-emerald-800'
          }`}
          role="status"
        >
          <div className="flex items-center gap-2">
            {statusMsg.type === 'error' ? <AlertCircle className="w-4 h-4" /> : <CheckCircle2 className="w-4 h-4" />}
            <span>{statusMsg.text}</span>
          </div>
          <button onClick={() => setStatusMsg(null)} className="opacity-70 hover:opacity-100">
            <X className="w-3.5 h-3.5" />
          </button>
        </div>
      )}

      {/* Universities Tab */}
      {activeTab === 'universities' && (
        <div className="space-y-4">
          <div className="rounded-xl border border-sky-200 bg-sky-50 px-4 py-2.5 text-xs text-sky-900">
            Universities ({universities.length}) are statutory affiliating bodies in the global master catalog — they are <strong>separate</strong> from active Institutes / Colleges ({colleges.length}) and Tenants ({tenants.length}).
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3 bg-white p-3.5 rounded-2xl border border-slate-200">
            <div>
              <label className="block text-[11px] font-semibold text-slate-600 mb-1">University Type</label>
              <select
                value={uniTypeFilter}
                onChange={(e) => setUniTypeFilter(e.target.value)}
                className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
              >
                <option value="">All Types</option>
                {UNIVERSITY_TYPES.map((t) => (
                  <option key={t.value} value={t.value}>
                    {t.label}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="block text-[11px] font-semibold text-slate-600 mb-1">District</label>
              <select
                value={uniDistrictFilter}
                onChange={(e) => setUniDistrictFilter(e.target.value)}
                className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
              >
                <option value="">All Districts</option>
                {universityDistricts.map((d) => (
                  <option key={d} value={d}>
                    {d}
                  </option>
                ))}
              </select>
            </div>
            <div className="flex items-end">
              <button
                type="button"
                onClick={() => {
                  setUniTypeFilter('');
                  setUniDistrictFilter('');
                }}
                className="px-3 py-2 rounded-xl border border-slate-200 text-xs font-semibold text-slate-600 hover:bg-slate-50"
              >
                Reset Filters
              </button>
            </div>
          </div>

          <DataTable
            columns={universityColumns}
            data={filteredUniversities}
            loading={loading}
            searchPlaceholder="Filter universities by name, code, or district..."
            actions={(row) => (
              <>
                <button
                  type="button"
                  title="Edit university"
                  onClick={() => openEditUniversity(row)}
                  className="p-1.5 rounded-lg border border-slate-200 text-slate-600 hover:bg-amber-50 hover:text-amber-700 transition-colors"
                >
                  <Pencil className="w-3.5 h-3.5" />
                </button>
                {row.isActive && (
                  <button
                    type="button"
                    title="Deactivate university"
                    onClick={() => setDeletingUniversity(row)}
                    className="p-1.5 rounded-lg border border-slate-200 text-slate-600 hover:bg-rose-50 hover:text-rose-700 transition-colors"
                  >
                    <Trash2 className="w-3.5 h-3.5" />
                  </button>
                )}
              </>
            )}
          />
        </div>
      )}

      {/* Institutes / Colleges Tab */}
      {activeTab === 'colleges' && (
        <div className="space-y-4">
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-3 bg-white p-3.5 rounded-2xl border border-slate-200">
            <div>
              <label className="block text-[11px] font-semibold text-slate-600 mb-1">University</label>
              <select
                value={collegeUniFilter}
                onChange={(e) => setCollegeUniFilter(e.target.value)}
                className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
              >
                <option value="">All Universities</option>
                {universities.map((u) => (
                  <option key={u.id} value={String(u.id)}>
                    {u.universityCode} — {u.universityName}
                  </option>
                ))}
                <option value="UNAFFILIATED">Unaffiliated</option>
              </select>
            </div>
            <div>
              <label className="block text-[11px] font-semibold text-slate-600 mb-1">District</label>
              <select
                value={collegeDistrictFilter}
                onChange={(e) => setCollegeDistrictFilter(e.target.value)}
                className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
              >
                <option value="">All Districts</option>
                {collegeDistricts.map((d) => (
                  <option key={d} value={d}>
                    {d}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="block text-[11px] font-semibold text-slate-600 mb-1">Institution Type</label>
              <select
                value={collegeTypeFilter}
                onChange={(e) => setCollegeTypeFilter(e.target.value)}
                className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
              >
                <option value="">All Types</option>
                {INSTITUTION_TYPES.map((t) => (
                  <option key={t.value} value={t.value}>
                    {t.label}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="block text-[11px] font-semibold text-slate-600 mb-1">Status</label>
              <select
                value={collegeStatusFilter}
                onChange={(e) => setCollegeStatusFilter(e.target.value)}
                className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
              >
                <option value="">All Statuses</option>
                {STATUS_OPTIONS.map((s) => (
                  <option key={s} value={s}>
                    {s}
                  </option>
                ))}
              </select>
            </div>
            <div className="flex items-end">
              <button
                type="button"
                onClick={() => {
                  setCollegeUniFilter('');
                  setCollegeDistrictFilter('');
                  setCollegeTypeFilter('');
                  setCollegeStatusFilter('');
                }}
                className="px-3 py-2 rounded-xl border border-slate-200 text-xs font-semibold text-slate-600 hover:bg-slate-50 w-full"
              >
                Reset Filters
              </button>
            </div>
          </div>

          <DataTable
            columns={collegeColumns}
            data={filteredColleges}
            loading={loading}
            searchPlaceholder="Filter institutes by name, code, city, or university..."
            actions={(row) => (
              <>
                <button
                  type="button"
                  title="Edit institute"
                  onClick={() => openEditCollege(row)}
                  className="p-1.5 rounded-lg border border-slate-200 text-slate-600 hover:bg-amber-50 hover:text-amber-700 transition-colors"
                >
                  <Pencil className="w-3.5 h-3.5" />
                </button>
                <button
                  type="button"
                  title="Remove institute"
                  onClick={() => setDeletingCollege(row)}
                  className="p-1.5 rounded-lg border border-slate-200 text-slate-600 hover:bg-rose-50 hover:text-rose-700 transition-colors"
                >
                  <Trash2 className="w-3.5 h-3.5" />
                </button>
              </>
            )}
          />
        </div>
      )}

      {/* Tenants Tab */}
      {activeTab === 'tenants' && (
        <DataTable
          columns={tenantColumns}
          data={tenants}
          loading={loading}
          searchPlaceholder="Filter tenants by name or ID..."
          actions={(row) => (
            <>
              <button
                type="button"
                title="Edit tenant"
                onClick={() => openEditTenant(row)}
                className="p-1.5 rounded-lg border border-slate-200 text-slate-600 hover:bg-amber-50 hover:text-amber-700 transition-colors"
              >
                <Pencil className="w-3.5 h-3.5" />
              </button>
              {row.tenantId !== 'default' && (
                <button
                  type="button"
                  title="Remove tenant"
                  onClick={() => setDeletingTenant(row)}
                  className="p-1.5 rounded-lg border border-slate-200 text-slate-600 hover:bg-rose-50 hover:text-rose-700 transition-colors"
                >
                  <Trash2 className="w-3.5 h-3.5" />
                </button>
              )}
            </>
          )}
        />
      )}

      {/* University Modal */}
      {universityModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/60 backdrop-blur-xs">
          <div className="w-full max-w-lg bg-white rounded-2xl shadow-2xl border border-slate-200 overflow-hidden">
            <div className="p-5 border-b border-slate-100 flex items-center justify-between bg-slate-50">
              <h3 className="text-sm font-bold text-slate-900">
                {editingUniversity
                  ? `Edit University (${editingUniversity.universityCode})`
                  : 'Add New University'}
              </h3>
              <button
                onClick={() => {
                  setUniversityModalOpen(false);
                  setEditingUniversity(null);
                }}
                className="text-slate-400 hover:text-slate-600"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <form onSubmit={handleSaveUniversity} className="p-5 space-y-3.5">
              {modalMsg && (
                <div className="p-3 rounded-xl text-xs flex items-center gap-2 bg-rose-50 text-rose-800 border border-rose-200">
                  <AlertCircle className="w-4 h-4 flex-shrink-0" />
                  <span>{modalMsg.text}</span>
                </div>
              )}

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">University Code *</label>
                  <input
                    type="text"
                    required
                    value={universityForm.universityCode}
                    onChange={(e) => setUniversityForm({ ...universityForm, universityCode: e.target.value })}
                    placeholder="e.g. GTU"
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs uppercase font-mono text-slate-800"
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">University Type *</label>
                  <select
                    required
                    value={universityForm.universityType}
                    onChange={(e) =>
                      setUniversityForm({ ...universityForm, universityType: e.target.value as UniversityType })
                    }
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                  >
                    {UNIVERSITY_TYPES.map((t) => (
                      <option key={t.value} value={t.value}>
                        {t.label}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">University Name *</label>
                <input
                  type="text"
                  required
                  value={universityForm.universityName}
                  onChange={(e) => setUniversityForm({ ...universityForm, universityName: e.target.value })}
                  placeholder="e.g. Gujarat Technological University"
                  className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                />
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">State *</label>
                  <input
                    type="text"
                    required
                    value={universityForm.state}
                    onChange={(e) => setUniversityForm({ ...universityForm, state: e.target.value })}
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">District *</label>
                  <input
                    type="text"
                    required
                    value={universityForm.district}
                    onChange={(e) => setUniversityForm({ ...universityForm, district: e.target.value })}
                    placeholder="e.g. Ahmedabad"
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                  />
                </div>
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Official Website</label>
                <input
                  type="url"
                  value={universityForm.website}
                  onChange={(e) => setUniversityForm({ ...universityForm, website: e.target.value })}
                  placeholder="https://www.gtu.ac.in"
                  className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs font-mono text-slate-800"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Source URL</label>
                <input
                  type="url"
                  value={universityForm.sourceUrl}
                  onChange={(e) => setUniversityForm({ ...universityForm, sourceUrl: e.target.value })}
                  placeholder="https://..."
                  className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs font-mono text-slate-800"
                />
              </div>

              <div className="flex items-center gap-2">
                <input
                  id="uni-active"
                  type="checkbox"
                  checked={universityForm.isActive}
                  onChange={(e) => setUniversityForm({ ...universityForm, isActive: e.target.checked })}
                  className="rounded border-slate-300"
                />
                <label htmlFor="uni-active" className="text-xs font-medium text-slate-700">
                  Active master record
                </label>
              </div>

              <div className="pt-2 flex items-center justify-end gap-2 border-t border-slate-100">
                <button
                  type="button"
                  onClick={() => {
                    setUniversityModalOpen(false);
                    setEditingUniversity(null);
                  }}
                  className="px-4 py-2 rounded-xl text-xs font-semibold text-slate-600 hover:bg-slate-100"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={saving}
                  className="px-4 py-2 bg-purple-600 hover:bg-purple-700 disabled:opacity-50 text-white rounded-xl text-xs font-bold shadow-sm"
                >
                  {saving ? 'Saving...' : editingUniversity ? 'Save Changes' : 'Add University'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Institute / College Modal */}
      {collegeModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/60 backdrop-blur-xs">
          <div className="w-full max-w-lg max-h-[90vh] overflow-y-auto bg-white rounded-2xl shadow-2xl border border-slate-200">
            <div className="p-5 border-b border-slate-100 flex items-center justify-between bg-slate-50 sticky top-0">
              <h3 className="text-sm font-bold text-slate-900">
                {editingCollege ? `Edit Institute (${editingCollege.code})` : 'Add New Institute / College'}
              </h3>
              <button
                onClick={() => {
                  setCollegeModalOpen(false);
                  setEditingCollege(null);
                }}
                className="text-slate-400 hover:text-slate-600"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <form onSubmit={handleSaveCollege} className="p-5 space-y-3.5">
              {modalMsg && (
                <div className="p-3 rounded-xl text-xs flex items-center gap-2 bg-rose-50 text-rose-800 border border-rose-200">
                  <AlertCircle className="w-4 h-4 flex-shrink-0" />
                  <span>{modalMsg.text}</span>
                </div>
              )}

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Institute Code *</label>
                  <input
                    type="text"
                    required
                    value={collegeForm.code}
                    onChange={(e) => setCollegeForm({ ...collegeForm, code: e.target.value })}
                    placeholder="e.g. GJ-GTU-028"
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs uppercase font-mono text-slate-800"
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Tenant Ownership *</label>
                  <select
                    required
                    disabled={Boolean(editingCollege)}
                    value={collegeForm.tenantId}
                    onChange={(e) => setCollegeForm({ ...collegeForm, tenantId: e.target.value })}
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs font-mono text-slate-800 disabled:bg-slate-50"
                  >
                    {tenants.map((t) => (
                      <option key={t.tenantId} value={t.tenantId}>
                        {t.tenantId} — {t.name}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">University Affiliation</label>
                <select
                  value={collegeForm.universityId}
                  onChange={(e) => setCollegeForm({ ...collegeForm, universityId: e.target.value })}
                  className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                >
                  <option value="">Unaffiliated / None</option>
                  {universities.map((u) => (
                    <option key={u.id} value={String(u.id)}>
                      {u.universityName} ({u.universityCode}) · {u.universityType}
                    </option>
                  ))}
                </select>
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Institute Name *</label>
                <input
                  type="text"
                  required
                  value={collegeForm.name}
                  onChange={(e) => setCollegeForm({ ...collegeForm, name: e.target.value })}
                  placeholder="e.g. L.D. College of Engineering"
                  className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                />
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Institution Type</label>
                  <select
                    value={collegeForm.institutionType}
                    onChange={(e) =>
                      setCollegeForm({
                        ...collegeForm,
                        institutionType: e.target.value as '' | InstitutionType,
                      })
                    }
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                  >
                    <option value="">Select type...</option>
                    {INSTITUTION_TYPES.map((t) => (
                      <option key={t.value} value={t.value}>
                        {t.label}
                      </option>
                    ))}
                  </select>
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Status</label>
                  <select
                    value={collegeForm.status}
                    onChange={(e) => setCollegeForm({ ...collegeForm, status: e.target.value })}
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                  >
                    {STATUS_OPTIONS.map((s) => (
                      <option key={s} value={s}>
                        {s}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">District</label>
                  <input
                    type="text"
                    value={collegeForm.district}
                    onChange={(e) => setCollegeForm({ ...collegeForm, district: e.target.value })}
                    placeholder="e.g. Ahmedabad"
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">City</label>
                  <input
                    type="text"
                    value={collegeForm.city}
                    onChange={(e) => setCollegeForm({ ...collegeForm, city: e.target.value })}
                    placeholder="e.g. Ahmedabad"
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                  />
                </div>
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Contact Email</label>
                  <input
                    type="email"
                    value={collegeForm.email}
                    onChange={(e) => setCollegeForm({ ...collegeForm, email: e.target.value })}
                    placeholder="info@college.erp"
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs font-mono text-slate-800"
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Phone</label>
                  <input
                    type="text"
                    value={collegeForm.phone}
                    onChange={(e) => setCollegeForm({ ...collegeForm, phone: e.target.value })}
                    placeholder="+91-9876543210"
                    className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs font-mono text-slate-800"
                  />
                </div>
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Address</label>
                <input
                  type="text"
                  value={collegeForm.address}
                  onChange={(e) => setCollegeForm({ ...collegeForm, address: e.target.value })}
                  placeholder="Campus address"
                  className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Website</label>
                <input
                  type="text"
                  value={collegeForm.website}
                  onChange={(e) => setCollegeForm({ ...collegeForm, website: e.target.value })}
                  placeholder="https://ldce.ac.in"
                  className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs font-mono text-slate-800"
                />
              </div>

              <div className="pt-2 flex items-center justify-end gap-2 border-t border-slate-100">
                <button
                  type="button"
                  onClick={() => {
                    setCollegeModalOpen(false);
                    setEditingCollege(null);
                  }}
                  className="px-4 py-2 rounded-xl text-xs font-semibold text-slate-600 hover:bg-slate-100"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={saving}
                  className="px-4 py-2 bg-purple-600 hover:bg-purple-700 disabled:opacity-50 text-white rounded-xl text-xs font-bold shadow-sm"
                >
                  {saving ? 'Saving...' : editingCollege ? 'Save Changes' : 'Create Institute'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Tenant Modal */}
      {tenantModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/60 backdrop-blur-xs">
          <div className="w-full max-w-lg bg-white rounded-2xl shadow-2xl border border-slate-200 overflow-hidden">
            <div className="p-5 border-b border-slate-100 flex items-center justify-between bg-slate-50">
              <div className="flex items-center gap-2">
                <div className="w-8 h-8 rounded-lg bg-purple-100 text-purple-700 flex items-center justify-center font-bold">
                  <Building2 className="w-4 h-4" />
                </div>
                <div>
                  <h3 className="text-sm font-bold text-slate-900">
                    {editingTenant ? `Edit Tenant (${editingTenant.tenantId})` : 'Provision New Institution Tenant'}
                  </h3>
                  <p className="text-[11px] text-slate-500">
                    {editingTenant ? 'Update tenant display name.' : 'Creates a tenant and its institution record.'}
                  </p>
                </div>
              </div>
              <button
                onClick={() => {
                  setTenantModalOpen(false);
                  setEditingTenant(null);
                }}
                className="text-slate-400 hover:text-slate-600"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <form onSubmit={handleSaveTenant} className="p-5 space-y-4">
              {modalMsg && (
                <div className="p-3 rounded-xl text-xs flex items-center gap-2 bg-rose-50 text-rose-800 border border-rose-200">
                  <AlertCircle className="w-4 h-4 flex-shrink-0" />
                  <span>{modalMsg.text}</span>
                </div>
              )}

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Institution Legal Name</label>
                <input
                  type="text"
                  required
                  value={tenantForm.name}
                  onChange={(e) => setTenantForm({ ...tenantForm, name: e.target.value })}
                  placeholder="e.g. Oxford Institute of Technology"
                  className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800 focus:outline-none focus:border-purple-500"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Tenant ID Code</label>
                <input
                  type="text"
                  required
                  disabled={Boolean(editingTenant)}
                  pattern="[A-Za-z0-9][A-Za-z0-9_-]{1,49}"
                  value={tenantForm.tenantId}
                  onChange={(e) => setTenantForm({ ...tenantForm, tenantId: e.target.value })}
                  placeholder="e.g. cx-oit"
                  className="w-full px-3 py-2 bg-white border border-slate-200 rounded-xl text-xs text-slate-800 font-mono focus:outline-none focus:border-purple-500 disabled:bg-slate-50"
                />
              </div>

              <div className="pt-2 flex items-center justify-end gap-2 border-t border-slate-100">
                <button
                  type="button"
                  onClick={() => {
                    setTenantModalOpen(false);
                    setEditingTenant(null);
                  }}
                  className="px-4 py-2 rounded-xl text-xs font-semibold text-slate-600 hover:bg-slate-100"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={saving}
                  className="px-4 py-2 bg-purple-600 hover:bg-purple-700 disabled:opacity-50 text-white rounded-xl text-xs font-bold shadow-sm"
                >
                  {saving ? 'Saving...' : editingTenant ? 'Save Changes' : 'Confirm Provisioning'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      <ConfirmDialog
        isOpen={Boolean(deletingUniversity)}
        title="Deactivate University"
        message={`Deactivate university "${deletingUniversity?.universityName || ''}" (${deletingUniversity?.universityCode || ''})? Affiliated institutes remain intact.`}
        confirmLabel="Deactivate"
        isDestructive
        onConfirm={() => void handleDeactivateUniversityConfirm()}
        onCancel={() => setDeletingUniversity(null)}
      />

      <ConfirmDialog
        isOpen={Boolean(deletingCollege)}
        title="Remove Institute"
        message={`Remove institute "${deletingCollege?.name || ''}" (${deletingCollege?.code || ''})? Existing historical records will be preserved.`}
        confirmLabel="Remove Institute"
        isDestructive
        onConfirm={() => void handleDeleteCollegeConfirm()}
        onCancel={() => setDeletingCollege(null)}
      />

      <ConfirmDialog
        isOpen={Boolean(deletingTenant)}
        title="Remove Tenant"
        message={`Remove tenant "${deletingTenant?.name || ''}" (${deletingTenant?.tenantId || ''})? Its active institutions will be deactivated.`}
        confirmLabel="Remove Tenant"
        isDestructive
        onConfirm={() => void handleDeleteTenantConfirm()}
        onCancel={() => setDeletingTenant(null)}
      />
    </div>
  );
}
