'use client';

import { type ReactNode } from 'react';
import ThemeToggle from './ThemeToggle';

export default function AuthThemeShell({ children, showToggle = true }: { children: ReactNode; showToggle?: boolean }) {
  return (
    <div className="auth-theme min-h-screen">
      {showToggle && <div className="fixed right-4 top-4 z-50 sm:right-6 sm:top-6"><ThemeToggle /></div>}
      {children}
    </div>
  );
}
