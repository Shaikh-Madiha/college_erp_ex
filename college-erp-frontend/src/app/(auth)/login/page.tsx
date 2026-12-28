'use client';

import React, { Suspense, useEffect, useState } from 'react';
import { useRouter, useSearchParams } from 'next/navigation';
import Link from 'next/link';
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
    <main className="auth-modern auth-editorial auth-login-page">
      <aside className="auth-login-art" aria-label="Campus life">
        <h1>YOUR CAMPUS.<br />ONE LOGIN.</h1>
      </aside>

      <section className="auth-login-content" aria-labelledby="login-heading">
        <div className="auth-login-form-wrap">
          <header className="auth-brand">
            <span className="auth-wordmark" aria-label="CodeX">CX</span>
          </header>
          <div className="auth-login-intro">
            <h2 id="login-heading">Sign in</h2>
          </div>

          {success && (
            <div role="status" className="auth-success">
              {success}
            </div>
          )}

          <form onSubmit={handleSubmit} className="auth-form">
            <div className="auth-field">
              <label htmlFor="login-identifier" className="auth-label">Email or username</label>
              <input
                id="login-identifier"
                className="auth-input"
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

            <div className="auth-field">
              <label htmlFor="login-password" className="auth-label">Password</label>
              <div className="auth-password-field">
                <input
                  id="login-password"
                  className="auth-input auth-input-trailing"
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
                  className="auth-password-toggle"
                  aria-label={showPassword ? 'Hide password' : 'Show password'}
                  aria-pressed={showPassword}
                  onClick={() => setShowPassword((visible) => !visible)}
                >
                  {showPassword ? 'Hide' : 'Show'}
                </button>
              </div>
              {error && (
                <p id="login-error" role="alert" className="auth-error">
                  {error}
                </p>
              )}
            </div>

            <div className="auth-forgot-link">
              <Link href="/forgot-password" className="auth-link">Forgot password?</Link>
            </div>

            <button
              className="auth-primary-button"
              type="submit"
              disabled={loading || !!success}
            >
              {loading && <span className="auth-spinner" aria-hidden="true" />}
              <span>{loading ? 'Signing in…' : 'Sign In'}</span>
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

          <p className="auth-footer">
            New student? <Link href="/register" className="auth-link">Join now</Link>
          </p>
        </div>
      </section>
    </main>
  );
}

export default function LoginPage() {
  return (
    <AuthThemeShell showToggle={false}>
      <Suspense fallback={<main className="auth-modern auth-editorial auth-login-loading">Loading sign in…</main>}>
        <LoginForm />
      </Suspense>
    </AuthThemeShell>
  );
}
