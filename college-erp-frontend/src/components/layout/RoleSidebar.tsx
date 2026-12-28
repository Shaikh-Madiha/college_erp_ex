'use client';

import React, { useState, useEffect } from 'react';
import Link from 'next/link';
import { usePathname, useRouter } from 'next/navigation';
import {
  LayoutDashboard,
  Building2,
  Users,
  GraduationCap,
  BookOpen,
  CalendarCheck,
  FileCheck2,
  Timer,
  Award,
  ShieldCheck,
  FileText,
  Settings,
  Layers,
  LogOut,
  ChevronRight,
  ShieldAlert,
  School,
  Clock,
  Sparkles,
  IndianRupee
} from 'lucide-react';
import {
  getStoredUser,
  getActiveRole,
  setActiveRole,
  getSwitchableRoles,
  getDefaultRouteForRole,
  ROLE_SUPER_ADMIN,
  ROLE_TENANT_ADMIN,
  ROLE_ADMIN,
  ROLE_DEPARTMENT_ADMIN,
  ROLE_FACULTY,
  ROLE_STUDENT,
  ROLE_BADGES
} from '@/lib/auth';
import { AuthUser } from '@/lib/types';
import { logoutSession } from '@/lib/api';

interface NavItem {
  label: string;
  href: string;
  icon: React.ComponentType<{ className?: string }>;
  badge?: string;
}

const NAV_ITEMS: Record<string, NavItem[]> = {
  [ROLE_SUPER_ADMIN]: [
    { label: 'Platform Overview', href: '/super-admin', icon: LayoutDashboard },
    { label: 'Users & Roles', href: '/super-admin/users', icon: Users },
    { label: 'Universities & Institutes', href: '/super-admin/tenants', icon: Building2 },
    { label: 'Sign-in History', href: '/super-admin/audit', icon: ShieldCheck },
  ],
  [ROLE_TENANT_ADMIN]: [
    { label: 'College Overview', href: '/tenant-admin', icon: LayoutDashboard },
    { label: 'Institutes', href: '/tenant-admin/institutes', icon: Building2 },
    { label: 'Admin Accounts', href: '/tenant-admin/admins', icon: Users },
    { label: 'Department Setup', href: '/admin/departments', icon: Building2 },
    { label: 'Academic Setup', href: '/admin/academics', icon: BookOpen },
    { label: 'Classes & Sections', href: '/admin/classes', icon: Layers },
    { label: 'Faculty Directory', href: '/admin/faculty', icon: Users },
    { label: 'Student Admissions', href: '/admin/students', icon: GraduationCap },
    { label: 'Campus Facilities', href: '/tenant-admin/campuses', icon: School },
    { label: 'Academic Settings', href: '/tenant-admin/settings', icon: Settings },
  ],
  [ROLE_ADMIN]: [
    { label: 'College Operations', href: '/admin', icon: LayoutDashboard },
    { label: 'Department Admins', href: '/admin/department-admins', icon: Users },
    { label: 'Academic Setup', href: '/admin/academics', icon: BookOpen },
    { label: 'Classes & Sections', href: '/admin/classes', icon: Layers },
    { label: 'Course Allocations', href: '/admin/allocations', icon: BookOpen },
    { label: 'Faculty Directory', href: '/admin/faculty', icon: Users },
    { label: 'Student Admissions', href: '/admin/students', icon: GraduationCap },
    { label: 'Exams & SGPA', href: '/admin/exams', icon: Award },
    { label: 'Fees & Billing', href: '/admin/fees', icon: IndianRupee },
    { label: 'Notices Board', href: '/notices', icon: FileText },
  ],
  [ROLE_DEPARTMENT_ADMIN]: [
    { label: 'Department Overview', href: '/admin', icon: LayoutDashboard },
    { label: 'Faculty Directory', href: '/admin/faculty', icon: Users },
    { label: 'Student Directory', href: '/admin/students', icon: GraduationCap },
    { label: 'Notices Board', href: '/notices', icon: FileText },
  ],
  [ROLE_FACULTY]: [
    { label: 'Teaching Dashboard', href: '/faculty', icon: LayoutDashboard },
    { label: 'My Classes & Cohorts', href: '/faculty/classes', icon: Users },
    { label: 'Syllabus & Material', href: '/faculty/syllabus', icon: BookOpen },
    { label: 'Assignments Lifecycle', href: '/faculty/assignments', icon: FileCheck2 },
    { label: 'Online Exam Studio', href: '/faculty/online-exams', icon: Timer },
    { label: 'Period Attendance', href: '/faculty/attendance', icon: CalendarCheck },
    { label: 'Marks & SGPA', href: '/faculty/marks', icon: Award },
    { label: 'Notices Board', href: '/notices', icon: FileText },
  ],
  [ROLE_STUDENT]: [
    { label: 'Student Dashboard', href: '/student', icon: LayoutDashboard },
    { label: 'Student Profile', href: '/student/profile', icon: Users },
    { label: 'Course Syllabus', href: '/student/syllabus', icon: BookOpen },
    { label: 'My Assignments', href: '/student/assignments', icon: FileCheck2 },
    { label: 'Online Examination', href: '/student/online-exams', icon: Timer },
    { label: 'My Attendance', href: '/student/attendance', icon: CalendarCheck },
    { label: 'Exam Schedule', href: '/student/exams', icon: Clock },
    { label: 'Results & SGPA', href: '/student/results', icon: Award },
    { label: 'Fees & Receipts', href: '/student/fees', icon: IndianRupee },
    { label: 'Notices Board', href: '/notices', icon: FileText },
  ],
};

const HIERARCHY_TITLES: Record<string, { scope: string; roleName: string; desc: string }> = {
  [ROLE_SUPER_ADMIN]: { scope: 'Platform', roleName: 'Super Admin', desc: 'Platform administration' },
  [ROLE_TENANT_ADMIN]: { scope: 'Tenant', roleName: 'Tenant Admin', desc: 'Tenant administration' },
  [ROLE_ADMIN]: { scope: 'College', roleName: 'College Admin', desc: 'College administration' },
  [ROLE_DEPARTMENT_ADMIN]: { scope: 'Department', roleName: 'Department Admin', desc: 'Assigned department' },
  [ROLE_FACULTY]: { scope: 'Teaching', roleName: 'Faculty Member', desc: 'Classes and students' },
  [ROLE_STUDENT]: { scope: 'Student', roleName: 'Student', desc: 'Personal academic account' },
};

export default function RoleSidebar({ onNavigate }: { onNavigate?: () => void }) {
  const pathname = usePathname();
  const router = useRouter();
  const [user, setUser] = useState<AuthUser | null>(null);
  const [activeRole, setActiveRoleState] = useState<string>('ROLE_STUDENT');

  useEffect(() => {
    setUser(getStoredUser());
    setActiveRoleState(getActiveRole());
  }, [pathname]);

  const items = NAV_ITEMS[activeRole] || NAV_ITEMS[ROLE_STUDENT];
  const hierarchy = HIERARCHY_TITLES[activeRole] || HIERARCHY_TITLES[ROLE_STUDENT];
  const badge = ROLE_BADGES[activeRole] || { label: 'User', icon: '👤', color: '' };
  const switchableRoles = getSwitchableRoles(user);

  const handleRoleSwitch = (role: string) => {
    setActiveRole(role);
    setActiveRoleState(role);
    onNavigate?.();
    const target = getDefaultRouteForRole(role);
    router.push(target);
  };

  const handleLogout = async () => {
    try { await logoutSession(); } catch { /* local session is cleared even if the API is unreachable */ }
    router.push('/login');
  };

  return (
    <aside className="w-[264px] bg-[#142238] text-slate-300 flex flex-col h-screen sticky top-0 border-r border-[#24334a] z-20 flex-shrink-0 select-none">
      {/* Brand & Role Hierarchy Header */}
      <div className="p-5 border-b border-[#293950]">
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-xl bg-[#d7e4f8] flex items-center justify-center text-[#172d4e] font-black text-base">
            <School className="h-5 w-5" aria-hidden="true" />
          </div>
          <div>
            <div className="text-sm font-bold text-white tracking-tight">College ERP</div>
            <div className="text-[10px] text-slate-400">Academic operations</div>
          </div>
        </div>

        {/* Active Role Card */}
        <div className="mt-4 p-3 rounded-xl bg-[#1b2b43] border border-[#31415a] flex items-center justify-between">
          <div>
            <div className="text-[10px] font-semibold text-[#a9c5ee] uppercase tracking-wider">
              {hierarchy.scope}
            </div>
            <div className="text-xs font-bold text-white flex items-center gap-1.5 mt-0.5">
              <span>{badge.icon}</span>
              <span>{hierarchy.roleName}</span>
            </div>
            <div className="text-[11px] text-slate-500">{hierarchy.desc}</div>
          </div>
        </div>
      </div>

      {/* Navigation Modules */}
      <div className="flex-1 overflow-y-auto p-3 space-y-1">
        <div className="px-3 py-2 text-[10px] uppercase font-bold text-slate-500 tracking-[0.12em]">
          Operational Navigation
        </div>
        {items.map((item) => {
          const isActive = pathname === item.href || pathname.startsWith(`${item.href}/`);
          const Icon = item.icon;
          return (
            <Link
              key={item.href}
              href={item.href}
              onClick={onNavigate}
              className={`flex items-center justify-between px-3 py-2.5 rounded-xl text-xs font-medium transition-all ${
                isActive
                  ? 'bg-[#2b4264] text-white font-semibold border border-[#405a80]'
                  : 'text-slate-400 hover:text-slate-100 hover:bg-[#1b2b43]'
              }`}
            >
              <div className="flex items-center gap-2.5">
                <Icon className={`w-4 h-4 ${isActive ? 'text-white' : 'text-slate-400'}`} />
                <span>{item.label}</span>
              </div>
              {item.badge && (
                <span className="text-[10px] font-mono px-1.5 py-0.5 rounded bg-emerald-500/20 text-emerald-300 font-bold border border-emerald-500/30">
                  {item.badge}
                </span>
              )}
            </Link>
          );
        })}

        {/* Hierarchy Quick Switcher if authorized */}
        {switchableRoles.length > 1 && (
          <div className="pt-4 mt-4 border-t border-slate-800/80">
            <div className="px-3 py-1 text-[10px] uppercase font-bold text-slate-500 tracking-wider">
              Hierarchy Portals
            </div>
            <div className="mt-1 space-y-1">
              {switchableRoles.map((role) => {
                if (role === activeRole) return null;
                const rBadge = ROLE_BADGES[role];
                const rTitle = HIERARCHY_TITLES[role]?.roleName || role;
                return (
                  <button
                    key={role}
                    type="button"
                    onClick={() => handleRoleSwitch(role)}
                    className="w-full flex items-center justify-between px-3 py-1.5 rounded-lg text-xs text-slate-400 hover:bg-slate-800/70 hover:text-slate-200 transition-colors"
                  >
                    <div className="flex items-center gap-2">
                      <span>{rBadge.icon}</span>
                      <span>{rTitle}</span>
                    </div>
                    <ChevronRight className="w-3.5 h-3.5 text-slate-600" />
                  </button>
                );
              })}
            </div>
          </div>
        )}
      </div>

      {/* User Footer & Signout */}
      <div className="p-3 border-t border-[#293950] bg-[#101d30]">
        <div className="flex items-center justify-between gap-2 p-2 rounded-xl hover:bg-slate-800/40 transition-colors">
          <div className="flex items-center gap-2 min-w-0">
            <div className="w-8 h-8 rounded-lg bg-slate-800 flex items-center justify-center text-white font-bold text-xs flex-shrink-0">
              {user?.firstName ? user.firstName[0] : 'U'}
            </div>
            <div className="min-w-0">
              <div className="text-xs font-semibold text-white truncate">
                {user?.firstName ? `${user.firstName} ${user.lastName || ''}`.trim() : user?.username}
              </div>
              <div className="text-[10px] text-slate-500 font-mono truncate">
                {user?.email}
              </div>
            </div>
          </div>

          <button
            onClick={handleLogout}
            className="p-1.5 rounded-lg text-slate-400 hover:text-rose-400 hover:bg-rose-500/10 transition-colors flex-shrink-0"
            title="Sign Out"
          >
            <LogOut className="w-4 h-4" />
          </button>
        </div>
      </div>
    </aside>
  );
}
