'use client';

import React, { Suspense, useEffect, useState } from 'react';
import { useRouter, useSearchParams } from 'next/navigation';
import Link from 'next/link';
import { ArrowRight, Eye, EyeOff, LockKeyhole, Mail } from 'lucide-react';
import { GoogleLogin, GoogleOAuthProvider, type CredentialResponse } from '@react-oauth/google';
import AuthThemeShell from '@/components/shared/AuthThemeShell';
import apiClient from '@/lib/api';
import {
  getDefaultRouteForRole,
  resolveHighestRole,
  setActiveRole,
  setStoredToken,
  setStoredUser,
} from '@/lib/auth';

function LoginForm() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const googleClientId = process.env.NEXT_PUBLIC_GOOGLE_CLIENT_ID || '';
  const [identifier, setIdentifier] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);

  useEffect(() => {
    if (searchParams.get('registered') && searchParams.get('identifier')) {
      const registeredIdentifier = searchParams.get('identifier') || '';
      setIdentifier(registeredIdentifier);
      setPassword('');
      setSuccess(`Account created for ${registeredIdentifier}. Sign in to continue.`);
    }
  }, [searchParams]);

  async function handleSubmit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError(null);
    setLoading(true);

    try {
      const response = await apiClient.post('/api/v1/auth/login', {
        usernameOrEmail: identifier.trim(),
        password,
      });

      if (!response.data?.success || !response.data?.data?.accessToken) {
        setError('We could not sign you in. Please check your details and try again.');
        return;
      }

      const authData = response.data.data;
      const token = authData.accessToken as string;
      setStoredToken(token);
      let userPayload = { ...authData };

      try {
        const profileResponse = await apiClient.get('/api/v1/auth/me', {
          headers: { Authorization: `Bearer ${token}` },
        });
        if (profileResponse.data?.success && profileResponse.data?.data) {
          userPayload = { ...userPayload, ...profileResponse.data.data };
        }
      } catch {
        // The successful login response still carries the assigned roles.
      }

      setStoredUser(userPayload);
      const assignedRole = resolveHighestRole(userPayload.roles || authData.roles || []);
      setActiveRole(assignedRole);
      setSuccess('Signed in. Opening your workspace…');
      window.setTimeout(() => router.push(getDefaultRouteForRole(assignedRole)), 450);
    } catch (requestError: any) {
      setError(requestError.response?.data?.message || 'Sign in failed. Check your details and try again.');
    } finally {
      setLoading(false);
    }
  }

  async function completeAuthSession(authData: any) {
    const token = authData.accessToken as string;
    setStoredToken(token);
    let userPayload = { ...authData };

    try {
      const profileResponse = await apiClient.get('/api/v1/auth/me', {
        headers: { Authorization: `Bearer ${token}` },
      });
      if (profileResponse.data?.success && profileResponse.data?.data) {
        userPayload = { ...userPayload, ...profileResponse.data.data };
      }
    } catch {
      // The successful login response still carries the assigned roles.
    }

    setStoredUser(userPayload);
    const assignedRole = resolveHighestRole(userPayload.roles || authData.roles || []);
    setActiveRole(assignedRole);
    setSuccess('Signed in. Opening your workspace…');
    window.setTimeout(() => router.push(getDefaultRouteForRole(assignedRole)), 450);
  }

  async function handleGoogleSuccess(credentialResponse: CredentialResponse) {
    const idToken = credentialResponse.credential;
    if (!idToken) {
      setError('Google sign-in did not return a credential. Please try again.');
      return;
    }
    setError(null);
    setLoading(true);
    try {
      const response = await apiClient.post('/api/v1/auth/google', { idToken });
      if (!response.data?.success || !response.data?.data?.accessToken) {
        setError('Google sign-in failed. Please try again.');
        return;
      }
      await completeAuthSession(response.data.data);
    } catch (requestError: any) {
      setError(requestError.response?.data?.message || 'Google sign-in failed. Please check your account and try again.');
    } finally {
      setLoading(false);
    }
  }

  return (
    <main className="auth-modern min-h-screen flex items-center justify-center px-4 pt-16 pb-8 sm:py-10">
      <div className="auth-stack w-full max-w-[400px]">
        <header className="auth-brand mb-7 flex items-center justify-center gap-3">
          <div
            className="auth-logo flex h-11 w-11 shrink-0 items-center justify-center rounded-xl text-[15px] font-extrabold tracking-tight text-white"
            aria-hidden="true"
          >
            CX
          </div>
          <span className="text-xl font-bold tracking-tight">CodeX College ERP</span>
        </header>

        <section className="auth-panel" aria-labelledby="login-heading">
          <div>
            <h1 id="login-heading">Sign in</h1>
            <p className="auth-subtitle mt-1.5 text-sm leading-6">We open the right workspace for your role.</p>
          </div>

          {success && (
            <div role="status" className="auth-success rounded-lg px-3.5 py-3 text-sm leading-5">
              {success}
            </div>
          )}

          <form onSubmit={handleSubmit} className="flex flex-col gap-5">
            <div className="auth-field">
              <label htmlFor="login-identifier" className="auth-label">Email or username</label>
              <div className="relative">
                <Mail
                  className="auth-field-icon pointer-events-none absolute left-3.5 top-1/2 h-[18px] w-[18px] -translate-y-1/2"
                  aria-hidden="true"
                />
                <input
                  id="login-identifier"
                  className="auth-input auth-input-leading w-full"
                  type="text"
                  autoComplete="username"
                  placeholder="Email or username"
                  value={identifier}
                  onChange={(event) => setIdentifier(event.target.value)}
                  aria-invalid={Boolean(error)}
                  aria-describedby={error ? 'login-error' : undefined}
                  required
                />
              </div>
            </div>

            <div className="auth-field">
              <label htmlFor="login-password" className="auth-label">Password</label>
              <div className="relative">
                <LockKeyhole
                  className="auth-field-icon pointer-events-none absolute left-3.5 top-1/2 h-[18px] w-[18px] -translate-y-1/2"
                  aria-hidden="true"
                />
                <input
                  id="login-password"
                  className="auth-input auth-input-leading auth-input-trailing w-full"
                  type={showPassword ? 'text' : 'password'}
                  autoComplete="current-password"
                  placeholder="Password"
                  value={password}
                  onChange={(event) => setPassword(event.target.value)}
                  aria-invalid={Boolean(error)}
                  aria-describedby={error ? 'login-error' : undefined}
                  required
                />
                <button
                  type="button"
                  className="auth-password-toggle absolute right-2 top-1/2 flex h-9 w-9 -translate-y-1/2 items-center justify-center rounded-md"
                  aria-label={showPassword ? 'Hide password' : 'Show password'}
                  aria-pressed={showPassword}
                  onClick={() => setShowPassword((visible) => !visible)}
                >
                  {showPassword ? <EyeOff className="h-[18px] w-[18px]" aria-hidden="true" /> : <Eye className="h-[18px] w-[18px]" aria-hidden="true" />}
                </button>
              </div>
              {error && (
                <p id="login-error" role="alert" className="auth-error mt-2 text-xs leading-5">
                  {error}
                </p>
              )}
            </div>

            <div className="flex justify-end -mt-1">
              <Link href="/forgot-password" className="auth-link text-sm font-medium">Forgot password?</Link>
            </div>

            <button
              className="auth-primary-button flex w-full items-center justify-center gap-2"
              type="submit"
              disabled={loading || !!success}
            >
              {loading && <span className="auth-spinner" aria-hidden="true" />}
              <span>{loading ? 'Signing in…' : 'Sign in'}</span>
              {!loading && <ArrowRight className="h-4 w-4" aria-hidden="true" />}
            </button>
          </form>

          {googleClientId && (
            <div className="mt-5 flex flex-col gap-3">
              <div className="relative flex items-center justify-center">
                <div className="w-full border-t border-slate-200 dark:border-slate-700" />
                <span className="bg-white px-3 text-xs text-slate-400 dark:bg-slate-900">or</span>
                <div className="w-full border-t border-slate-200 dark:border-slate-700" />
              </div>
              <div className="flex justify-center">
                <GoogleOAuthProvider clientId={googleClientId}>
                  <GoogleLogin
                    onSuccess={handleGoogleSuccess}
                    onError={() => setError('Google sign-in was cancelled or failed.')}
                    text="continue_with"
                    shape="rectangular"
                    width="340"
                  />
                </GoogleOAuthProvider>
              </div>
            </div>
          )}

          <p className="auth-footer text-center text-sm">
            New student? <Link href="/register" className="auth-link font-semibold">Create an account</Link>
          </p>
        </section>
      </div>
    </main>
  );
}

export default function LoginPage() {
  return (
    <AuthThemeShell>
      <Suspense fallback={<main className="auth-modern min-h-screen flex items-center justify-center px-4 text-sm">Loading sign in…</main>}>
        <LoginForm />
      </Suspense>
    </AuthThemeShell>
  );
}
