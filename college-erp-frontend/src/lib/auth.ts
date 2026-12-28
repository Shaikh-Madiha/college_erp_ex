'use client';

import Cookies from 'js-cookie';
import { AuthUser } from './types';

let accessTokenInMemory: string | null = null;
const ACTIVE_COLLEGE_KEY = 'erp_active_college';

if (typeof window !== 'undefined') {
  // Remove access tokens persisted by earlier client versions.
  window.localStorage.removeItem('token');
  Cookies.remove('token');
}

export const ROLE_SUPER_ADMIN = 'ROLE_SUPER_ADMIN';
export const ROLE_TENANT_ADMIN = 'ROLE_TENANT_ADMIN';
export const ROLE_ADMIN = 'ROLE_ADMIN';
export const ROLE_DEPARTMENT_ADMIN = 'ROLE_DEPARTMENT_ADMIN';
export const ROLE_FACULTY = 'ROLE_FACULTY';
export const ROLE_STUDENT = 'ROLE_STUDENT';

export const ROLE_ROUTES: Record<string, string> = {
  [ROLE_SUPER_ADMIN]: '/super-admin',
  [ROLE_TENANT_ADMIN]: '/tenant-admin',
  [ROLE_ADMIN]: '/admin',
  [ROLE_DEPARTMENT_ADMIN]: '/admin',
  [ROLE_FACULTY]: '/faculty',
  [ROLE_STUDENT]: '/student',
};

export const ROLE_LABELS: Record<string, string> = {
  [ROLE_SUPER_ADMIN]: 'Super Admin (Platform Owner)',
  [ROLE_TENANT_ADMIN]: 'Tenant Admin (College Scoped)',
  [ROLE_ADMIN]: 'Academic Admin (College Operations)',
  [ROLE_DEPARTMENT_ADMIN]: 'Department Admin (Single Department)',
  [ROLE_FACULTY]: 'Faculty (Teaching & Assessment)',
  [ROLE_STUDENT]: 'Student (Learner)',
};

export const ROLE_BADGES: Record<string, { label: string; color: string; icon: string }> = {
  [ROLE_SUPER_ADMIN]: { label: 'Platform Owner', color: 'bg-purple-500/10 text-purple-400 border-purple-500/30', icon: '👑' },
  [ROLE_TENANT_ADMIN]: { label: 'Tenant Admin', color: 'bg-indigo-500/10 text-indigo-400 border-indigo-500/30', icon: '🏢' },
  [ROLE_ADMIN]: { label: 'College Admin', color: 'bg-blue-500/10 text-blue-400 border-blue-500/30', icon: '🛠️' },
  [ROLE_DEPARTMENT_ADMIN]: { label: 'Dept Admin', color: 'bg-cyan-500/10 text-cyan-400 border-cyan-500/30', icon: '🏛️' },
  [ROLE_FACULTY]: { label: 'Faculty', color: 'bg-emerald-500/10 text-emerald-400 border-emerald-500/30', icon: '👨‍🏫' },
  [ROLE_STUDENT]: { label: 'Student', color: 'bg-amber-500/10 text-amber-400 border-amber-500/30', icon: '🎓' },
};

const ROLE_HIERARCHY_LEVELS: Record<string, number> = {
  [ROLE_SUPER_ADMIN]: 6,
  [ROLE_TENANT_ADMIN]: 5,
  [ROLE_ADMIN]: 4,
  [ROLE_DEPARTMENT_ADMIN]: 3,
  [ROLE_FACULTY]: 2,
  [ROLE_STUDENT]: 1,
};

export function getStoredUser(): AuthUser | null {
  if (typeof window === 'undefined') return null;
  const userStr = localStorage.getItem('user');
  if (!userStr) return null;
  try {
    const user = JSON.parse(userStr) as AuthUser;
    const activeCollegeJson = localStorage.getItem(ACTIVE_COLLEGE_KEY);
    if (!activeCollegeJson) return user;
    let activeCollege: { id: number; code?: string; name?: string };
    try {
      activeCollege = JSON.parse(activeCollegeJson);
    } catch {
      localStorage.removeItem(ACTIVE_COLLEGE_KEY);
      return user;
    }
    const canSwitchCollege = (user.roles || []).some((role) =>
      [ROLE_SUPER_ADMIN, ROLE_TENANT_ADMIN, ROLE_ADMIN].includes(role)
    );
    return canSwitchCollege && activeCollege.id
      ? { ...user, collegeId: activeCollege.id, collegeCode: activeCollege.code, collegeName: activeCollege.name }
      : user;
  } catch {
    return null;
  }
}

export function setActiveCollegeContext(college: { id: number; code?: string; name?: string }): void {
  if (typeof window === 'undefined') return;
  localStorage.setItem(ACTIVE_COLLEGE_KEY, JSON.stringify(college));
}

export function setStoredUser(user: AuthUser): void {
  if (typeof window === 'undefined') return;
  localStorage.setItem('user', JSON.stringify(user));
  const roles = Array.isArray(user.roles) ? user.roles : [];
  Cookies.set('erp_roles', roles.join(','), { path: '/', sameSite: 'lax', expires: 7 });
  const existingActive = localStorage.getItem('activeRole');
  const switchable = getSwitchableRoles(user);
  const resolved = existingActive && switchable.includes(existingActive) ? existingActive : resolveHighestRole(roles);
  if (resolved) {
    localStorage.setItem('activeRole', resolved);
    Cookies.set('erp_active_role', resolved, { path: '/', sameSite: 'lax', expires: 7 });
  }
}

export function getStoredToken(): string | null {
  if (typeof window === 'undefined') return null;
  return accessTokenInMemory;
}

export function setStoredToken(token: string): void {
  if (typeof window === 'undefined') return;
  accessTokenInMemory = token;
}

export function removeAuthSession(): void {
  if (typeof window === 'undefined') return;
  accessTokenInMemory = null;
  localStorage.removeItem('user');
  localStorage.removeItem('activeRole');
  localStorage.removeItem(ACTIVE_COLLEGE_KEY);
  Cookies.remove('erp_roles', { path: '/' });
  Cookies.remove('erp_active_role', { path: '/' });
}

export function resolveHighestRole(roles: string[] = []): string {
  if (roles.includes(ROLE_SUPER_ADMIN)) return ROLE_SUPER_ADMIN;
  if (roles.includes(ROLE_TENANT_ADMIN)) return ROLE_TENANT_ADMIN;
  if (roles.includes(ROLE_ADMIN)) return ROLE_ADMIN;
  if (roles.includes(ROLE_DEPARTMENT_ADMIN)) return ROLE_DEPARTMENT_ADMIN;
  if (roles.includes(ROLE_FACULTY)) return ROLE_FACULTY;
  if (roles.includes(ROLE_STUDENT)) return ROLE_STUDENT;
  return roles[0] || ROLE_STUDENT;
}

export function getActiveRole(): string {
  if (typeof window === 'undefined') return ROLE_STUDENT;
  const user = getStoredUser();
  if (!user || !user.roles || user.roles.length === 0) return ROLE_STUDENT;

  const storedActive = localStorage.getItem('activeRole');
  const switchable = getSwitchableRoles(user);
  if (storedActive && switchable.includes(storedActive)) {
    return storedActive;
  }

  const highest = resolveHighestRole(user.roles);
  localStorage.setItem('activeRole', highest);
  Cookies.set('erp_active_role', highest, { path: '/', sameSite: 'lax', expires: 7 });
  return highest;
}

export function getSwitchableRoles(user: AuthUser | null): string[] {
  if (!user || !user.roles || user.roles.length === 0) return [];
  const accessible = new Set<string>();
  const highestLevel = Math.max(
    ...user.roles.map((r) => ROLE_HIERARCHY_LEVELS[r] || 0)
  );

  // Hierarchical portal delegation:
  // Super Admin -> Super Admin, Tenant Admin, Admin, Faculty, Student
  // Tenant Admin -> Tenant Admin, Admin, Faculty, Student
  // Admin -> Admin, Faculty, Student
  // Faculty -> Faculty, Student
  // Student -> Student only
  if (highestLevel >= ROLE_HIERARCHY_LEVELS[ROLE_SUPER_ADMIN]) {
    [ROLE_SUPER_ADMIN, ROLE_TENANT_ADMIN, ROLE_ADMIN, ROLE_DEPARTMENT_ADMIN, ROLE_FACULTY, ROLE_STUDENT].forEach((r) => accessible.add(r));
  } else if (highestLevel >= ROLE_HIERARCHY_LEVELS[ROLE_TENANT_ADMIN]) {
    [ROLE_TENANT_ADMIN, ROLE_ADMIN, ROLE_DEPARTMENT_ADMIN, ROLE_FACULTY, ROLE_STUDENT].forEach((r) => accessible.add(r));
  } else if (highestLevel >= ROLE_HIERARCHY_LEVELS[ROLE_ADMIN]) {
    [ROLE_ADMIN, ROLE_DEPARTMENT_ADMIN, ROLE_FACULTY, ROLE_STUDENT].forEach((r) => accessible.add(r));
  } else if (highestLevel >= ROLE_HIERARCHY_LEVELS[ROLE_DEPARTMENT_ADMIN]) {
    [ROLE_DEPARTMENT_ADMIN, ROLE_FACULTY, ROLE_STUDENT].forEach((r) => accessible.add(r));
  } else if (highestLevel >= ROLE_HIERARCHY_LEVELS[ROLE_FACULTY]) {
    [ROLE_FACULTY, ROLE_STUDENT].forEach((r) => accessible.add(r));
  } else {
    user.roles.forEach((r) => {
      if (r in ROLE_HIERARCHY_LEVELS) accessible.add(r);
    });
  }

  return Array.from(accessible).sort(
    (a, b) => (ROLE_HIERARCHY_LEVELS[b] || 0) - (ROLE_HIERARCHY_LEVELS[a] || 0)
  );
}

export function canAccessRolePortal(user: AuthUser | null, targetRole: string): boolean {
  return getSwitchableRoles(user).includes(targetRole);
}

export function setActiveRole(role: string): void {
  if (typeof window === 'undefined') return;
  const user = getStoredUser();
  if (!user) return;

  if (canAccessRolePortal(user, role)) {
    localStorage.setItem('activeRole', role);
    Cookies.set('erp_active_role', role, { path: '/', sameSite: 'lax', expires: 7 });
  }
}

export function getDefaultRouteForRole(role: string): string {
  return ROLE_ROUTES[role] || '/login';
}
