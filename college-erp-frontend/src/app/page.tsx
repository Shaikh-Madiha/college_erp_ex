'use client';

import { useEffect } from 'react';
import { useRouter } from 'next/navigation';
import { getActiveRole, getDefaultRouteForRole, setStoredUser } from '@/lib/auth';
import { apiClient, restoreAccessToken } from '@/lib/api';

export default function RootPage() {
  const router = useRouter();

  useEffect(() => {
    let active = true;
    void restoreAccessToken().then(() => apiClient.get('/api/v1/auth/me')).then((response) => {
      if (!active) return;
      if (response.data?.data) setStoredUser(response.data.data);
      const activeRole = getActiveRole();
      const route = getDefaultRouteForRole(activeRole);
      router.replace(route);
    }).catch(() => {
      if (active) router.replace('/login');
    });
    return () => { active = false; };
  }, [router]);

  return (
    <div className="erp-loading-screen min-h-screen bg-slate-950 flex items-center justify-center">
      <div className="flex flex-col items-center gap-3">
        <div className="w-10 h-10 border-4 border-sky-500/20 border-t-sky-500 rounded-full animate-spin"></div>
        <p className="text-xs text-slate-400 font-mono">Routing to role workspace...</p>
      </div>
    </div>
  );
}
