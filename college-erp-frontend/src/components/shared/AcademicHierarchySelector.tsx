'use client';

import React, { useMemo } from 'react';
import {
  CollegeOption,
  DepartmentOption,
  ProgramOption,
  UniversityOption,
} from '@/lib/types';

export const UNAFFILIATED_KEY = 'UNAFFILIATED';

interface AcademicHierarchySelectorProps {
  universities: UniversityOption[];
  colleges: CollegeOption[];
  departments?: DepartmentOption[];
  programs?: ProgramOption[];
  selectedUniversityType?: string;
  onUniversityTypeChange?: (type: string) => void;
  selectedUniversityId: string;
  onUniversityChange: (universityId: string) => void;
  selectedCollegeId: string;
  onCollegeChange: (collegeId: string) => void;
  selectedDepartmentId?: string;
  onDepartmentChange?: (departmentId: string) => void;
  selectedProgramId?: string;
  onProgramChange?: (programId: string) => void;
  showTypeFilter?: boolean;
  showDepartment?: boolean;
  showProgram?: boolean;
  required?: boolean;
  variant?: 'dark' | 'light';
  children?: React.ReactNode;
}

const UNIVERSITY_TYPES = [
  { value: '', label: 'All University Types' },
  { value: 'STATE', label: 'State Public University' },
  { value: 'CENTRAL', label: 'Central University' },
  { value: 'PRIVATE', label: 'State Private University' },
  { value: 'DEEMED', label: 'Deemed University' },
];

export default function AcademicHierarchySelector({
  universities,
  colleges,
  departments = [],
  programs = [],
  selectedUniversityType = '',
  onUniversityTypeChange,
  selectedUniversityId,
  onUniversityChange,
  selectedCollegeId,
  onCollegeChange,
  selectedDepartmentId = '',
  onDepartmentChange,
  selectedProgramId = '',
  onProgramChange,
  showTypeFilter = true,
  showDepartment = false,
  showProgram = false,
  required = false,
  variant = 'light',
  children,
}: AcademicHierarchySelectorProps) {
  const isDark = variant === 'dark';
  const labelClass = isDark
    ? 'auth-label'
    : 'block text-xs font-semibold text-slate-700 mb-1';
  const selectClass = isDark
    ? 'auth-input auth-select w-full'
    : 'w-full px-3 py-2.5 bg-white border border-slate-200 rounded-lg text-sm text-slate-800 focus:outline-none focus:border-blue-500 focus:ring-2 focus:ring-blue-100 disabled:bg-slate-50 disabled:text-slate-400';

  const filteredUniversities = useMemo(() => {
    if (!selectedUniversityType) return universities;
    return universities.filter((u) => u.universityType === selectedUniversityType);
  }, [universities, selectedUniversityType]);

  const hasUnaffiliatedColleges = useMemo(
    () => colleges.some((c) => c.universityId == null),
    [colleges]
  );

  const filteredColleges = useMemo(() => {
    if (!selectedUniversityId) {
      return selectedUniversityType
        ? colleges.filter((c) =>
            filteredUniversities.some((u) => u.id === c.universityId)
          )
        : colleges;
    }
    if (selectedUniversityId === UNAFFILIATED_KEY) {
      return colleges.filter((c) => c.universityId == null);
    }
    return colleges.filter((c) => c.universityId === Number(selectedUniversityId));
  }, [colleges, selectedUniversityId, selectedUniversityType, filteredUniversities]);

  const filteredDepartments = useMemo(() => {
    if (!selectedCollegeId) return [];
    return departments.filter((d) => d.collegeId === Number(selectedCollegeId));
  }, [departments, selectedCollegeId]);

  const filteredPrograms = useMemo(() => {
    if (!selectedDepartmentId) return [];
    return programs.filter((p) => p.departmentId === Number(selectedDepartmentId));
  }, [programs, selectedDepartmentId]);

  const handleTypeChange = (value: string) => {
    onUniversityTypeChange?.(value);
    onUniversityChange('');
    onCollegeChange('');
    onDepartmentChange?.('');
    onProgramChange?.('');
  };

  const handleUniversityChange = (value: string) => {
    onUniversityChange(value);
    onCollegeChange('');
    onDepartmentChange?.('');
    onProgramChange?.('');
  };

  const handleCollegeChange = (value: string) => {
    onCollegeChange(value);
    onDepartmentChange?.('');
    onProgramChange?.('');
  };

  const handleDepartmentChange = (value: string) => {
    onDepartmentChange?.(value);
    onProgramChange?.('');
  };

  return (
    <div className="grid grid-cols-1 gap-5 md:grid-cols-2">
      {showTypeFilter && onUniversityTypeChange && (
        <div className={isDark ? 'auth-field' : undefined}>
          <label htmlFor="register-university-type" className={labelClass}>University type</label>
          <select
            value={selectedUniversityType}
            onChange={(e) => handleTypeChange(e.target.value)}
            id="register-university-type"
            className={selectClass}
          >
            {UNIVERSITY_TYPES.map((t) => (
              <option key={t.value || 'ALL'} value={t.value}>
                {t.label}
              </option>
            ))}
          </select>
        </div>
      )}

      <div className={isDark ? 'auth-field' : undefined}>
        <label htmlFor="register-university" className={labelClass}>University</label>
        <select
          value={selectedUniversityId}
          onChange={(e) => handleUniversityChange(e.target.value)}
          id="register-university"
          className={selectClass}
        >
          <option value="">All Universities</option>
          {filteredUniversities.map((u) => (
            <option key={u.id} value={String(u.id)}>
              {u.name} ({u.code}){u.district ? ` · ${u.district}` : ''}
            </option>
          ))}
          {hasUnaffiliatedColleges && (
            <option value={UNAFFILIATED_KEY}>Other / Unaffiliated Institutions</option>
          )}
        </select>
      </div>

      <div className={isDark ? 'auth-field' : undefined}>
        <label htmlFor="register-college" className={labelClass}>
          Institute or college{required ? <span className={isDark ? 'auth-required' : undefined}> *</span> : null}
        </label>
        <select
          value={selectedCollegeId}
          onChange={(e) => handleCollegeChange(e.target.value)}
          required={required}
          disabled={filteredColleges.length === 0}
          id="register-college"
          className={selectClass}
        >
          <option value="">
            {filteredColleges.length === 0
              ? 'No institutes linked to this selection'
              : 'Select institute or college...'}
          </option>
          {filteredColleges.map((c) => (
            <option key={c.id} value={String(c.id)}>
              {c.name} ({c.code}){c.city ? ` · ${c.city}` : ''}
            </option>
          ))}
        </select>
      </div>

      {showDepartment && onDepartmentChange && (
        <div className={isDark ? 'auth-field' : undefined}>
          <label htmlFor="register-department" className={labelClass}>
            Department{required ? <span className={isDark ? 'auth-required' : undefined}> *</span> : null}
          </label>
          <select
            value={selectedDepartmentId}
            onChange={(e) => handleDepartmentChange(e.target.value)}
            required={required}
            disabled={!selectedCollegeId || filteredDepartments.length === 0}
            id="register-department"
            className={selectClass}
          >
            <option value="">
              {!selectedCollegeId
                ? 'Select institute first...'
                : filteredDepartments.length === 0
                  ? 'No departments configured'
                  : 'Select department...'}
            </option>
            {filteredDepartments.map((d) => (
              <option key={d.id} value={String(d.id)}>
                {d.name} ({d.code})
              </option>
            ))}
          </select>
        </div>
      )}

      {showProgram && onProgramChange && (
        <div className={isDark ? 'auth-field' : undefined}>
          <label htmlFor="register-program" className={labelClass}>
            Degree program{required ? <span className={isDark ? 'auth-required' : undefined}> *</span> : null}
          </label>
          <select
            value={selectedProgramId}
            onChange={(e) => onProgramChange(e.target.value)}
            required={required}
            disabled={!selectedDepartmentId || filteredPrograms.length === 0}
            id="register-program"
            className={selectClass}
          >
            <option value="">
              {!selectedDepartmentId
                ? 'Select department first...'
                : filteredPrograms.length === 0
                  ? 'No programs configured'
                  : 'Select program...'}
            </option>
            {filteredPrograms.map((p) => (
              <option key={p.id} value={String(p.id)}>
                {p.name} ({p.code})
                {p.durationYears ? ` · ${p.durationYears} yrs` : ''}
              </option>
            ))}
          </select>
        </div>
      )}

      {children}
    </div>
  );
}
