import { NextRequest, NextResponse } from 'next/server';

const PORTAL_ROUTE_ACCESS: Array<{ prefix: string; allowedRoles: string[] }> = [
  { prefix: '/super-admin', allowedRoles: ['ROLE_SUPER_ADMIN'] },
  { prefix: '/tenant-admin', allowedRoles: ['ROLE_TENANT_ADMIN', 'ROLE_SUPER_ADMIN'] },
  { prefix: '/admin', allowedRoles: ['ROLE_DEPARTMENT_ADMIN', 'ROLE_ADMIN', 'ROLE_TENANT_ADMIN', 'ROLE_SUPER_ADMIN'] },
  { prefix: '/faculty', allowedRoles: ['ROLE_FACULTY', 'ROLE_DEPARTMENT_ADMIN', 'ROLE_ADMIN', 'ROLE_TENANT_ADMIN', 'ROLE_SUPER_ADMIN'] },
  { prefix: '/student', allowedRoles: ['ROLE_STUDENT', 'ROLE_FACULTY', 'ROLE_DEPARTMENT_ADMIN', 'ROLE_ADMIN', 'ROLE_TENANT_ADMIN', 'ROLE_SUPER_ADMIN'] },
];

const ROLE_PRIORITY = [
  'ROLE_SUPER_ADMIN',
  'ROLE_TENANT_ADMIN',
  'ROLE_ADMIN',
  'ROLE_DEPARTMENT_ADMIN',
  'ROLE_FACULTY',
  'ROLE_STUDENT',
];

const ROLE_DEFAULT_ROUTES: Record<string, string> = {
  ROLE_SUPER_ADMIN: '/super-admin',
  ROLE_TENANT_ADMIN: '/tenant-admin',
  ROLE_ADMIN: '/admin',
  ROLE_DEPARTMENT_ADMIN: '/admin',
  ROLE_FACULTY: '/faculty',
  ROLE_STUDENT: '/student',
};

export function middleware(request: NextRequest) {
  const { pathname } = request.nextUrl;

  const publicPaths = ['/login', '/register', '/forgot-password', '/reset-password'];
  if (publicPaths.some((path) => pathname === path || pathname.startsWith(`${path}/`))) {
    return NextResponse.next();
  }

  const matchedRule = PORTAL_ROUTE_ACCESS.find(
    (rule) => pathname === rule.prefix || pathname.startsWith(`${rule.prefix}/`)
  );
  const sessionCookie = request.cookies.get('erp_session')?.value;
  if (sessionCookie !== '1') {
    const loginUrl = new URL('/login', request.url);
    loginUrl.searchParams.set('redirect', pathname);
    return NextResponse.redirect(loginUrl);
  }

  if (!matchedRule) return NextResponse.next();

  const activeRole = request.cookies.get('erp_active_role')?.value || '';
  const rolesCookie = request.cookies.get('erp_roles')?.value || '';
  const userRoles = rolesCookie
    .split(',')
    .map((r) => r.trim())
    .filter(Boolean);

  // If we have role cookies, enforce portal-level RBAC on the server before rendering
  if (userRoles.length > 0 || activeRole) {
    const effectiveRoles = userRoles.length > 0 ? userRoles : [activeRole];
    const hasPortalAccess = effectiveRoles.some((role) => matchedRule.allowedRoles.includes(role));

    if (!hasPortalAccess) {
      const highestAllowed = ROLE_PRIORITY.find((r) => effectiveRoles.includes(r)) || '';
      const fallbackRole =
        (activeRole && effectiveRoles.includes(activeRole) && ROLE_DEFAULT_ROUTES[activeRole]
          ? activeRole
          : highestAllowed);
      const fallbackTarget = fallbackRole ? ROLE_DEFAULT_ROUTES[fallbackRole] : '/login';
      return NextResponse.redirect(new URL(fallbackTarget, request.url));
    }
  }

  return NextResponse.next();
}

export const config = {
  matcher: ['/((?!api/|actuator/health|_next/static|_next/image|favicon.ico).*)'],
};
