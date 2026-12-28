'use client';

import React, { useEffect, useMemo, useRef, useState } from 'react';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import AcademicHierarchySelector, { UNAFFILIATED_KEY } from '@/components/shared/AcademicHierarchySelector';
import AuthThemeShell from '@/components/shared/AuthThemeShell';
import apiClient from '@/lib/api';
import { ROLE_STUDENT } from '@/lib/auth';
import type { RegistrationOptions, RoleOption } from '@/lib/types';

const DEFAULT_ROLES: RoleOption[] = [
  { code: ROLE_STUDENT, label: 'Student', description: 'Learner / Academic Cohorts & Coursework' },
];

export default function RegisterPage() {
  const router = useRouter();
  const formRef = useRef<HTMLFormElement>(null);
  const [currentStep, setCurrentStep] = useState(0);
  const [username, setUsername] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [firstName, setFirstName] = useState('');
  const [lastName, setLastName] = useState('');
  const [phoneNumber, setPhoneNumber] = useState('');
  const [selectedUniversityType, setSelectedUniversityType] = useState('');
  const [selectedUniversityId, setSelectedUniversityId] = useState('');
  const [selectedCollegeId, setSelectedCollegeId] = useState<number | ''>('');
  const [selectedDepartmentId, setSelectedDepartmentId] = useState<number | ''>('');
  const [selectedProgramId, setSelectedProgramId] = useState<number | ''>('');
  const [currentSemester, setCurrentSemester] = useState(1);
  const [rollNumber, setRollNumber] = useState('');
  const [enrolmentNo, setEnrolmentNo] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [showConfirmPassword, setShowConfirmPassword] = useState(false);
  const [fieldErrors, setFieldErrors] = useState<{ password?: string; confirmPassword?: string }>({});
  const [options, setOptions] = useState<RegistrationOptions>({
    roles: DEFAULT_ROLES,
    universities: [],
    colleges: [],
    departments: [],
    programs: [],
  });
  const [loading, setLoading] = useState(false);
  const [fetchingOptions, setFetchingOptions] = useState(true);
  const [metadataLoadFailed, setMetadataLoadFailed] = useState(false);
  const [reloadAttempt, setReloadAttempt] = useState(0);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);

  useEffect(() => {
    let mounted = true;
    async function loadOptions() {
      setFetchingOptions(true);
      setMetadataLoadFailed(false);
      setError(null);
      try {
        const response = await apiClient.get('/api/v1/auth/registration-options');
        if (mounted && response.data?.success && response.data?.data) {
          const data: RegistrationOptions = response.data.data;
          setOptions({
            roles: data.roles || DEFAULT_ROLES,
            universities: data.universities || [],
            colleges: data.colleges || [],
            departments: data.departments || [],
            programs: data.programs || [],
          });
          if (data.colleges?.length) {
            const firstAffiliated = data.colleges.find((college) => college.universityId != null) || data.colleges[0];
            setSelectedUniversityId(firstAffiliated.universityId != null ? String(firstAffiliated.universityId) : UNAFFILIATED_KEY);
            setSelectedCollegeId(firstAffiliated.id);
          } else {
            setSelectedUniversityId('');
            setSelectedCollegeId('');
            setError('No active institutions are configured yet. Please contact an administrator.');
          }
        }
      } catch (requestError: any) {
        if (mounted) {
          setMetadataLoadFailed(true);
          const detail = requestError?.response?.data?.message ||
            (typeof requestError?.response?.data === 'string' ? requestError.response.data : null) ||
            (requestError?.response?.status ? `HTTP ${requestError.response.status}` : null);
          setError(detail
            ? `Unable to load institution metadata from server (${detail}).`
            : 'Unable to load institution metadata from server. Please check backend connectivity.');
        }
      } finally {
        if (mounted) setFetchingOptions(false);
      }
    }
    void loadOptions();
    return () => { mounted = false; };
  }, [reloadAttempt]);

  const availableDepartments = useMemo(
    () => options.departments.filter((department) => !selectedCollegeId || department.collegeId === Number(selectedCollegeId)),
    [options.departments, selectedCollegeId]
  );
  const availablePrograms = useMemo(
    () => options.programs.filter((program) => !selectedDepartmentId || program.departmentId === Number(selectedDepartmentId)),
    [options.programs, selectedDepartmentId]
  );
  const selectedProgram = useMemo(
    () => options.programs.find((program) => program.id === Number(selectedProgramId)),
    [options.programs, selectedProgramId]
  );
  const semesterOptions = useMemo(() => {
    const total = selectedProgram?.totalSemesters && selectedProgram.totalSemesters > 0 ? selectedProgram.totalSemesters : 8;
    return Array.from({ length: total }, (_, index) => index + 1);
  }, [selectedProgram]);

  function continueRegistration() {
    if (formRef.current?.reportValidity()) {
      setCurrentStep((step) => Math.min(step + 1, 2));
    }
  }

  useEffect(() => {
    if (currentSemester > semesterOptions.length) setCurrentSemester(1);
  }, [semesterOptions.length, currentSemester]);

  useEffect(() => {
    if (!selectedCollegeId) {
      setSelectedDepartmentId('');
      return;
    }
    setSelectedDepartmentId((previous) => {
      if (!availableDepartments.length) return '';
      return availableDepartments.some((department) => department.id === Number(previous)) ? previous : availableDepartments[0].id;
    });
  }, [availableDepartments, selectedCollegeId]);

  useEffect(() => {
    if (!selectedDepartmentId) {
      setSelectedProgramId('');
      return;
    }
    setSelectedProgramId((previous) => {
      if (!availablePrograms.length) return '';
      return availablePrograms.some((program) => program.id === Number(previous)) ? previous : availablePrograms[0].id;
    });
  }, [availablePrograms, selectedDepartmentId]);

  async function handleSubmit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError(null);
    setSuccess(null);
    setFieldErrors({});

    if (password !== confirmPassword) {
      setFieldErrors({ confirmPassword: 'Passwords do not match. Please verify your entries.' });
      setCurrentStep(1);
      return;
    }
    if (password.length < 6) {
      setFieldErrors({ password: 'Password must be at least 6 characters long.' });
      setCurrentStep(1);
      return;
    }

    setLoading(true);
    try {
      const payload: Record<string, unknown> = {
        username: username.trim(),
        email: email.trim().toLowerCase(),
        password,
        firstName: firstName.trim(),
        lastName: lastName.trim(),
        phoneNumber: phoneNumber.trim() || undefined,
        roleName: ROLE_STUDENT,
      };

      if (selectedCollegeId) {
        payload.collegeId = Number(selectedCollegeId);
        const college = options.colleges.find((item) => item.id === Number(selectedCollegeId));
        if (college) {
          payload.collegeCode = college.code;
          payload.collegeName = college.name;
        }
      }
      if (selectedDepartmentId) {
        payload.departmentId = Number(selectedDepartmentId);
        const department = options.departments.find((item) => item.id === Number(selectedDepartmentId));
        if (department) {
          payload.departmentCode = department.code;
          payload.departmentName = department.name;
        }
      }
      if (selectedProgramId) {
        payload.programId = Number(selectedProgramId);
        const program = options.programs.find((item) => item.id === Number(selectedProgramId));
        if (program) payload.programName = program.name;
      }
      payload.currentSemester = Number(currentSemester) || 1;
      payload.rollNumber = rollNumber.trim() || undefined;
      payload.enrolmentNo = enrolmentNo.trim() || undefined;

      const response = await apiClient.post('/api/v1/auth/register', payload);
      if (response.data?.success) {
        setSuccess(`Registration successful for ${username}! Redirecting to login portal...`);
        window.setTimeout(() => router.push(`/login?registered=1&identifier=${encodeURIComponent(username)}`), 1200);
      } else {
        setError(response.data?.message || 'Failed to complete registration.');
      }
    } catch (requestError: any) {
      setError(requestError.response?.data?.message || requestError.message || 'Registration failed. Please check your data and network connection.');
    } finally {
      setLoading(false);
    }
  }

  return (
    <AuthThemeShell showToggle={false}>
      <main className="auth-modern auth-editorial auth-register-page">
        <div className="auth-register-wrap">
          <header className="auth-register-header">
            <span className="auth-wordmark" aria-label="CodeX">CX</span>
            <h1 id="registration-heading">JOIN YOUR COLLEGE</h1>
            <p>Fields marked <span className="auth-required">*</span> are required.</p>
          </header>

          <section className="auth-register-content" aria-labelledby="registration-heading">
            <ol className="auth-step-list" aria-label="Registration steps">
              {['Your details', 'Account', 'College'].map((step, index) => (
                <li key={step} aria-current={currentStep === index ? 'step' : undefined}>
                  <span>{step}</span>
                </li>
              ))}
            </ol>
            <div className="auth-progress-track" aria-hidden="true">
              <span style={{ width: `${(currentStep / 2) * 100}%` }} />
            </div>

            {error && (
              <div role="alert" className="auth-error-panel">
                <span>{error}</span>
                {metadataLoadFailed && (
                  <button
                    type="button"
                    onClick={() => setReloadAttempt((count) => count + 1)}
                    disabled={fetchingOptions}
                    className="auth-link"
                  >
                    {fetchingOptions ? 'Retrying…' : 'Retry'}
                  </button>
                )}
              </div>
            )}

            {success && <div role="status" className="auth-success">{success}</div>}

            <form ref={formRef} onSubmit={handleSubmit} className="auth-registration-form">
              {currentStep === 0 && (
                <section aria-labelledby="your-details-heading">
                  <h2 id="your-details-heading" className="auth-step-heading">Your details</h2>
                  <div className="auth-field-grid">
                    <div className="auth-field">
                      <label htmlFor="first-name" className="auth-label">First name <span className="auth-required">*</span></label>
                      <input
                        id="first-name"
                        className="auth-input"
                        type="text"
                        autoComplete="given-name"
                        required
                        value={firstName}
                        onChange={(event) => setFirstName(event.target.value)}
                        placeholder="First name"
                      />
                    </div>
                    <div className="auth-field">
                      <label htmlFor="last-name" className="auth-label">Last name</label>
                      <input
                        id="last-name"
                        className="auth-input"
                        type="text"
                        autoComplete="family-name"
                        value={lastName}
                        onChange={(event) => setLastName(event.target.value)}
                        placeholder="Last name (optional)"
                      />
                    </div>
                    <div className="auth-field auth-field-full">
                      <label htmlFor="register-phone" className="auth-label">Phone number</label>
                      <input
                        id="register-phone"
                        className="auth-input"
                        type="tel"
                        autoComplete="tel"
                        value={phoneNumber}
                        onChange={(event) => setPhoneNumber(event.target.value)}
                        placeholder="Phone number (optional)"
                      />
                    </div>
                  </div>
                </section>
              )}

              {currentStep === 1 && (
                <section aria-labelledby="account-heading">
                  <h2 id="account-heading" className="auth-step-heading">Account</h2>
                  <div className="auth-field-grid">
                    <div className="auth-field">
                      <label htmlFor="register-username" className="auth-label">Username <span className="auth-required">*</span></label>
                      <input
                        id="register-username"
                        className="auth-input"
                        type="text"
                        autoComplete="username"
                        required
                        value={username}
                        onChange={(event) => setUsername(event.target.value)}
                        placeholder="Choose a username"
                      />
                    </div>
                    <div className="auth-field">
                      <label htmlFor="register-email" className="auth-label">Email <span className="auth-required">*</span></label>
                      <input
                        id="register-email"
                        className="auth-input"
                        type="email"
                        autoComplete="email"
                        required
                        value={email}
                        onChange={(event) => setEmail(event.target.value)}
                        placeholder="you@example.com"
                      />
                    </div>
                    <div className="auth-field">
                      <label htmlFor="register-password" className="auth-label">
                        Password <span className="auth-required">*</span> <span className="auth-hint">(min 6 characters)</span>
                      </label>
                      <div className="auth-password-field">
                        <input
                          id="register-password"
                          className="auth-input auth-input-trailing"
                          type={showPassword ? 'text' : 'password'}
                          autoComplete="new-password"
                          required
                          minLength={6}
                          value={password}
                          onChange={(event) => {
                            setPassword(event.target.value);
                            setFieldErrors((current) => ({ ...current, password: undefined }));
                          }}
                          placeholder="At least 6 characters"
                          aria-invalid={!!fieldErrors.password}
                          aria-describedby={fieldErrors.password ? 'register-password-error' : undefined}
                        />
                        <button
                          type="button"
                          className="auth-password-toggle"
                          aria-label={showPassword ? 'Hide password' : 'Show password'}
                          aria-pressed={showPassword}
                          onClick={() => setShowPassword((visible) => !visible)}
                        >
                          {showPassword ? 'Hide' : 'Show'}
                        </button>
                      </div>
                      {fieldErrors.password && (
                        <p id="register-password-error" role="alert" className="auth-error">{fieldErrors.password}</p>
                      )}
                    </div>
                    <div className="auth-field">
                      <label htmlFor="confirm-password" className="auth-label">
                        Confirm password <span className="auth-required">*</span>
                      </label>
                      <div className="auth-password-field">
                        <input
                          id="confirm-password"
                          className="auth-input auth-input-trailing"
                          type={showConfirmPassword ? 'text' : 'password'}
                          autoComplete="new-password"
                          required
                          minLength={6}
                          value={confirmPassword}
                          onChange={(event) => {
                            setConfirmPassword(event.target.value);
                            setFieldErrors((current) => ({ ...current, confirmPassword: undefined }));
                          }}
                          placeholder="Enter password again"
                          aria-invalid={!!fieldErrors.confirmPassword}
                          aria-describedby={fieldErrors.confirmPassword ? 'confirm-password-error' : undefined}
                        />
                        <button
                          type="button"
                          className="auth-password-toggle"
                          aria-label={showConfirmPassword ? 'Hide confirm password' : 'Show confirm password'}
                          aria-pressed={showConfirmPassword}
                          onClick={() => setShowConfirmPassword((visible) => !visible)}
                        >
                          {showConfirmPassword ? 'Hide' : 'Show'}
                        </button>
                      </div>
                      {fieldErrors.confirmPassword && (
                        <p id="confirm-password-error" role="alert" className="auth-error">{fieldErrors.confirmPassword}</p>
                      )}
                    </div>
                  </div>
                </section>
              )}

              {currentStep === 2 && (
                <section aria-labelledby="your-college-heading">
                  <h2 id="your-college-heading" className="auth-step-heading">College</h2>
                  <AcademicHierarchySelector
                    universities={options.universities || []}
                    colleges={options.colleges}
                    departments={options.departments}
                    programs={options.programs}
                    selectedUniversityType={selectedUniversityType}
                    onUniversityTypeChange={setSelectedUniversityType}
                    selectedUniversityId={selectedUniversityId}
                    onUniversityChange={setSelectedUniversityId}
                    selectedCollegeId={selectedCollegeId ? String(selectedCollegeId) : ''}
                    onCollegeChange={(id) => setSelectedCollegeId(id ? Number(id) : '')}
                    selectedDepartmentId={selectedDepartmentId ? String(selectedDepartmentId) : ''}
                    onDepartmentChange={(id) => setSelectedDepartmentId(id ? Number(id) : '')}
                    selectedProgramId={selectedProgramId ? String(selectedProgramId) : ''}
                    onProgramChange={(id) => setSelectedProgramId(id ? Number(id) : '')}
                    showTypeFilter
                    showDepartment
                    showProgram
                    required
                    variant="dark"
                  >
                    <div className="auth-field">
                      <label htmlFor="current-semester" className="auth-label">Current semester</label>
                      <select
                        id="current-semester"
                        className="auth-input auth-select"
                        value={currentSemester}
                        onChange={(event) => setCurrentSemester(Number(event.target.value))}
                      >
                        {semesterOptions.map((semester) => (
                          <option key={semester} value={semester}>Semester {semester}</option>
                        ))}
                      </select>
                    </div>
                    <div className="auth-field">
                      <label htmlFor="roll-number" className="auth-label">
                        Roll number <span className="auth-hint">(optional)</span>
                      </label>
                      <input
                        id="roll-number"
                        className="auth-input"
                        type="text"
                        value={rollNumber}
                        onChange={(event) => setRollNumber(event.target.value)}
                        placeholder="Roll number"
                      />
                    </div>
                    <div className="auth-field">
                      <label htmlFor="enrolment-number" className="auth-label">
                        Enrolment number <span className="auth-hint">(auto-generated if empty)</span>
                      </label>
                      <input
                        id="enrolment-number"
                        className="auth-input"
                        type="text"
                        value={enrolmentNo}
                        onChange={(event) => setEnrolmentNo(event.target.value)}
                        placeholder="Leave blank to auto-generate"
                      />
                    </div>
                  </AcademicHierarchySelector>
                </section>
              )}

              <div className="auth-step-actions">
                {currentStep > 0 && (
                  <button
                    type="button"
                    className="auth-secondary-button"
                    onClick={() => setCurrentStep((step) => Math.max(step - 1, 0))}
                    disabled={loading}
                  >
                    Back
                  </button>
                )}
                {currentStep < 2 ? (
                  <button type="button" className="auth-primary-button" onClick={continueRegistration}>
                    Continue
                  </button>
                ) : (
                  <button
                    type="submit"
                    disabled={loading || !!success}
                    className="auth-primary-button"
                  >
                    {loading && <span className="auth-spinner" aria-hidden="true" />}
                    <span>{loading ? 'Creating account…' : 'Create Account'}</span>
                  </button>
                )}
              </div>
            </form>

            <p className="auth-footer">
              Already registered? <Link href="/login" className="auth-link">Sign in</Link>
            </p>
          </section>
        </div>
      </main>
    </AuthThemeShell>
  );
}
