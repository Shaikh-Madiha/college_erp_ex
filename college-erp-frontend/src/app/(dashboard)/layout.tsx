'use client';

import React, { useEffect, useState } from 'react';
import { usePathname, useRouter } from 'next/navigation';
import DashboardLayout from '@/components/layout/DashboardLayout';
import { apiClient, restoreAccessToken } from '@/lib/api';
import {
  canAccessRolePortal,
  getDefaultRouteForRole,
  resolveHighestRole,
  setActiveRole,
  setStoredUser,
  ROLE_ADMIN,
  ROLE_DEPARTMENT_ADMIN,
  ROLE_FACULTY,
  ROLE_STUDENT,
  ROLE_SUPER_ADMIN,
  ROLE_TENANT_ADMIN,
} from '@/lib/auth';

const PATH_TO_ROLE: Array<{ prefix: string; role: string }> = [
  { prefix: '/super-admin', role: ROLE_SUPER_ADMIN },
  { prefix: '/tenant-admin', role: ROLE_TENANT_ADMIN },
  { prefix: '/admin', role: ROLE_DEPARTMENT_ADMIN },
  { prefix: '/faculty', role: ROLE_FACULTY },
  { prefix: '/student', role: ROLE_STUDENT },
];

export default function DashboardRootLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  const router = useRouter();
  const pathname = usePathname();
  const [authorized, setAuthorized] = useState(false);

  useEffect(() => {
    let mounted = true;
    const restoreSession = async () => {
      try {
        await restoreAccessToken();
        const response = await apiClient.get('/api/v1/auth/me');
        const user = response.data?.data;
        if (user) {
          setStoredUser(user);
          const matchedPortal = PATH_TO_ROLE.find(
            (p) => pathname === p.prefix || pathname.startsWith(`${p.prefix}/`)
          );
          if (matchedPortal) {
            if (!canAccessRolePortal(user, matchedPortal.role)) {
              const fallback = getDefaultRouteForRole(resolveHighestRole(user.roles || []));
              if (mounted) router.replace(fallback);
              return;
            }
            const userRoles: string[] = user.roles || [];
            if (matchedPortal.prefix === '/admin' && !userRoles.includes(ROLE_ADMIN) && userRoles.includes(ROLE_DEPARTMENT_ADMIN)) {
              setActiveRole(ROLE_DEPARTMENT_ADMIN);
            } else if (matchedPortal.prefix === '/admin' && (userRoles.includes(ROLE_ADMIN) || userRoles.includes(ROLE_TENANT_ADMIN) || userRoles.includes(ROLE_SUPER_ADMIN))) {
              setActiveRole(ROLE_ADMIN);
            } else {
              setActiveRole(matchedPortal.role);
            }
          }
        }
        if (mounted) setAuthorized(true);
      } catch {
        if (mounted) router.replace('/login');
      }
    };
    void restoreSession();
    return () => { mounted = false; };
  }, [router, pathname]);

  if (!authorized) {
    return (
      <div className="erp-loading-screen min-h-screen bg-slate-900 flex items-center justify-center">
        <div className="flex flex-col items-center gap-3">
          <div className="w-8 h-8 border-3 border-sky-500/20 border-t-sky-500 rounded-full animate-spin"></div>
          <span className="text-xs text-slate-400 font-mono">Verifying authorization...</span>
        </div>
      </div>
    );
  }

  return <DashboardLayout>{children}</DashboardLayout>;
}
