'use client';

import React, { useState } from 'react';
import RoleSidebar from './RoleSidebar';
import Topbar from './Topbar';
import { ErpChangeEvent, useRealtimeRefresh } from '@/lib/realtime';

interface DashboardLayoutProps {
  children: React.ReactNode;
}

export default function DashboardLayout({ children }: DashboardLayoutProps) {
  const [mobileSidebarOpen, setMobileSidebarOpen] = useState(false);
  const [liveToast, setLiveToast] = useState<ErpChangeEvent | null>(null);

  useRealtimeRefresh('*', (event) => {
    setLiveToast(event);
    window.setTimeout(() => {
      setLiveToast((prev) => (prev?.eventId === event.eventId ? null : prev));
    }, 3500);
  });

  return (
    <div className="erp-app-shell min-h-screen overflow-x-hidden bg-[#f6f8fb] flex flex-col antialiased">
      <a className="erp-skip-link" href="#main-content">Skip to main content</a>
      <div className="flex flex-1 w-full">
        {/* 1. Left Sidebar (Fixed 260px desktop, overlay mobile) */}
        <div className="hidden lg:block">
          <RoleSidebar />
        </div>

        {/* Mobile Sidebar Overlay */}
        {mobileSidebarOpen && (
          <div className="fixed inset-0 z-50 flex lg:hidden" role="dialog" aria-modal="true" aria-label="Main navigation">
            <button
              type="button"
              className="fixed inset-0 bg-[#111111]/60"
              onClick={() => setMobileSidebarOpen(false)}
              aria-label="Close navigation"
            />
            <div className="relative z-10 w-64">
              <RoleSidebar onNavigate={() => setMobileSidebarOpen(false)} />
            </div>
          </div>
        )}

        {/* Center Zone + Topbar */}
        <div className="flex-1 flex flex-col min-w-0">
          <Topbar onToggleSidebar={() => setMobileSidebarOpen(!mobileSidebarOpen)} />
          <main id="main-content" tabIndex={-1} className="erp-workspace erp-content flex-1 min-w-0 px-4 py-5 sm:px-6 lg:px-8 lg:py-7 w-full">
            {children}
          </main>
        </div>
      </div>

      {liveToast && (
        <div className="erp-live-toast fixed bottom-4 right-4 z-50 max-w-sm rounded-xl bg-slate-900 text-white border border-emerald-500/40 shadow-2xl px-4 py-3 text-xs flex items-center gap-2.5 animate-fade-in">
          <span className="w-2 h-2 rounded-full bg-emerald-400 animate-pulse flex-shrink-0" />
          <div className="min-w-0">
            <div className="font-semibold text-emerald-300 uppercase tracking-wider text-[10px]">
              Update · {liveToast.entityType}
            </div>
            <div className="truncate text-slate-200">{liveToast.summary || `${liveToast.action} by ${liveToast.actorUsername || 'system'}`}</div>
          </div>
        </div>
      )}
    </div>
  );
}
