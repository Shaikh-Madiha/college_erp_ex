'use client';

import React, { useState, useEffect, useRef, useCallback } from 'react';
import { useRouter } from 'next/navigation';
import {
  Search,
  Bell,
  Calendar,
  ChevronDown,
  LogOut,
  Layers,
  CheckCircle2,
  GraduationCap,
  Users,
  BookOpen,
  FileText,
  Loader2,
  X,
} from 'lucide-react';
import {
  getStoredUser,
  getActiveRole,
  setActiveRole,
  getSwitchableRoles,
  getDefaultRouteForRole,
  setActiveCollegeContext,
  ROLE_BADGES,
  ROLE_LABELS,
  ROLE_FACULTY,
  ROLE_STUDENT,
} from '@/lib/auth';
import { AuthUser, College, CollegeSettings, NoticeItem } from '@/lib/types';
import apiClient, { logoutSession } from '@/lib/api';
import ThemeToggle from '@/components/shared/ThemeToggle';

interface TopbarProps {
  onToggleSidebar?: () => void;
}

interface SearchResultItem {
  id: string;
  type: 'Student' | 'Faculty' | 'Course' | 'Notice';
  title: string;
  subtitle: string;
  route: string;
}

const READ_NOTICES_KEY = 'erp_read_notice_ids';

export default function Topbar({ onToggleSidebar }: TopbarProps) {
  const router = useRouter();
  const containerRef = useRef<HTMLDivElement>(null);
  const [user, setUser] = useState<AuthUser | null>(null);
  const [activeRole, setActiveRoleState] = useState<string>('ROLE_STUDENT');
  const [collegeSettings, setCollegeSettings] = useState<CollegeSettings | null>(null);
  const [accessibleColleges, setAccessibleColleges] = useState<College[]>([]);

  const [showRoleMenu, setShowRoleMenu] = useState(false);
  const [showUserMenu, setShowUserMenu] = useState(false);
  const [showNotifMenu, setShowNotifMenu] = useState(false);

  const [notices, setNotices] = useState<NoticeItem[]>([]);
  const [readNoticeIds, setReadNoticeIds] = useState<string[]>([]);

  const [searchQuery, setSearchQuery] = useState('');
  const [searchResults, setSearchResults] = useState<SearchResultItem[]>([]);
  const [searchLoading, setSearchLoading] = useState(false);
  const [searchOpen, setSearchOpen] = useState(false);

  const loadTopbarData = useCallback(async (u: AuthUser | null) => {
    const params = u?.collegeId ? { collegeId: u.collegeId } : {};
    const [settingsRes, noticesRes] = await Promise.all([
      apiClient.get('/api/v1/tenant-admin/settings', { params }).catch(() => null),
      apiClient.get('/api/v1/notices', { params: { ...params, size: 5 } }).catch(() => null),
    ]);

    if (settingsRes?.data?.success && settingsRes?.data?.data) {
      setCollegeSettings(settingsRes.data.data);
    }
    const noticeList = noticesRes?.data?.data?.content || noticesRes?.data?.data || [];
    if (Array.isArray(noticeList)) {
      setNotices(noticeList);
    }
  }, []);

  useEffect(() => {
    const u = getStoredUser();
    setUser(u);
    setActiveRoleState(getActiveRole());
    try {
      const savedRead = localStorage.getItem(READ_NOTICES_KEY);
      if (savedRead) {
        const parsed = JSON.parse(savedRead);
        if (Array.isArray(parsed)) setReadNoticeIds(parsed);
      }
    } catch {
      // ignore storage errors
    }
  }, [loadTopbarData]);

  useEffect(() => {
    let active = true;
    apiClient.get('/api/v1/colleges').then((response) => {
      if (!active) return;
      const list: College[] = Array.isArray(response.data?.data) ? response.data.data : [];
      setAccessibleColleges(list);
      if (list.length === 0) return;

      const current = getStoredUser();
      const selected = list.find((college) => college.id === current?.collegeId) || list[0];
      const needsRescope = current?.collegeId !== selected.id;
      setActiveCollegeContext({ id: selected.id, code: selected.code, name: selected.name });
      const scopedUser = getStoredUser();
      if (scopedUser) setUser(scopedUser);
      if (needsRescope) {
        window.location.reload();
        return;
      }
      void loadTopbarData(scopedUser);
    }).catch(() => {
      if (active) {
        setAccessibleColleges([]);
        void loadTopbarData(getStoredUser());
      }
    });
    return () => { active = false; };
  }, [loadTopbarData]);

  useEffect(() => {
    const handleClickOutside = (event: MouseEvent) => {
      if (containerRef.current && !containerRef.current.contains(event.target as Node)) {
        setShowRoleMenu(false);
        setShowUserMenu(false);
        setShowNotifMenu(false);
        setSearchOpen(false);
      }
    };
    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        setShowRoleMenu(false);
        setShowUserMenu(false);
        setShowNotifMenu(false);
        setSearchOpen(false);
      }
    };
    document.addEventListener('mousedown', handleClickOutside);
    document.addEventListener('keydown', handleKeyDown);
    return () => {
      document.removeEventListener('mousedown', handleClickOutside);
      document.removeEventListener('keydown', handleKeyDown);
    };
  }, []);

  useEffect(() => {
    const q = searchQuery.trim();
    if (q.length < 2) {
      setSearchResults([]);
      setSearchLoading(false);
      return;
    }

    const timer = setTimeout(async () => {
      setSearchLoading(true);
      setSearchOpen(true);
      try {
        const collegeParam = user?.collegeId ? { collegeId: user.collegeId } : {};
        const canSearchStudents = activeRole !== ROLE_STUDENT;

        const [subjectsRes, noticesRes, studentsRes, facultyRes] = await Promise.all([
          apiClient.get('/api/v1/academic/subjects', { params: { ...collegeParam, search: q, size: 4 } }).catch(() => null),
          apiClient.get('/api/v1/notices', { params: { ...collegeParam, size: 20 } }).catch(() => null),
          canSearchStudents
            ? apiClient.get('/api/v1/students', { params: { ...collegeParam, search: q, size: 4 } }).catch(() => null)
            : Promise.resolve(null),
          apiClient.get('/api/v1/faculty', { params: { ...collegeParam, search: q, size: 4 } }).catch(() => null),
        ]);

        const items: SearchResultItem[] = [];
        const qLower = q.toLowerCase();

        const stuList = studentsRes?.data?.data?.content || [];
        if (Array.isArray(stuList)) {
          stuList.forEach((s: { publicId?: string; id?: number; fullName?: string; enrolmentNo?: string; programCode?: string }) => {
            items.push({
              id: `stu-${s.publicId || s.id}`,
              type: 'Student',
              title: s.fullName || 'Student',
              subtitle: `${s.enrolmentNo || ''}${s.programCode ? ` · ${s.programCode}` : ''}`,
              route: activeRole === ROLE_FACULTY ? '/faculty/classes' : '/admin/students',
            });
          });
        }

        const facList = facultyRes?.data?.data?.content || [];
        if (Array.isArray(facList)) {
          facList.forEach((f: { publicId?: string; id?: number; fullName?: string; employeeId?: string; departmentCode?: string }) => {
            items.push({
              id: `fac-${f.publicId || f.id}`,
              type: 'Faculty',
              title: f.fullName || 'Faculty',
              subtitle: `${f.employeeId || ''}${f.departmentCode ? ` · ${f.departmentCode}` : ''}`,
              route: activeRole === ROLE_STUDENT ? '/student/syllabus' : activeRole === ROLE_FACULTY ? '/faculty' : '/admin/faculty',
            });
          });
        }

        const subList = subjectsRes?.data?.data?.content || [];
        if (Array.isArray(subList)) {
          subList.forEach((c: { publicId?: string; id?: number; code?: string; name?: string; semesterNumber?: number }) => {
            items.push({
              id: `course-${c.publicId || c.id}`,
              type: 'Course',
              title: `${c.code ? `${c.code}: ` : ''}${c.name || 'Course'}`,
              subtitle: c.semesterNumber ? `Semester ${c.semesterNumber}` : 'Course Syllabus',
              route:
                activeRole === ROLE_STUDENT
                  ? '/student/syllabus'
                  : activeRole === ROLE_FACULTY
                  ? '/faculty/syllabus'
                  : '/admin/allocations',
            });
          });
        }

        const noticeList = noticesRes?.data?.data?.content || noticesRes?.data?.data || [];
        if (Array.isArray(noticeList)) {
          noticeList
            .filter(
              (n: NoticeItem) =>
                n.title?.toLowerCase().includes(qLower) ||
                n.content?.toLowerCase().includes(qLower) ||
                n.category?.toLowerCase().includes(qLower)
            )
            .slice(0, 4)
            .forEach((n: NoticeItem) => {
              items.push({
                id: `notice-${n.publicId || n.id}`,
                type: 'Notice',
                title: n.title,
                subtitle: `${n.category} · ${new Date(n.publishedAt).toLocaleDateString()}`,
                route: '/notices',
              });
            });
        }

        setSearchResults(items);
      } finally {
        setSearchLoading(false);
      }
    }, 250);

    return () => clearTimeout(timer);
  }, [searchQuery, activeRole, user?.collegeId]);

  const switchableRoles = getSwitchableRoles(user);
  const roleBadge = ROLE_BADGES[activeRole] || { label: 'User', color: 'bg-slate-100 text-slate-700', icon: '👤' };

  const unreadNotices = notices.filter((n) => !readNoticeIds.includes(String(n.publicId || n.id)));

  const handleMarkAllRead = () => {
    const allIds = Array.from(new Set([...readNoticeIds, ...notices.map((n) => String(n.publicId || n.id))]));
    setReadNoticeIds(allIds);
    try {
      localStorage.setItem(READ_NOTICES_KEY, JSON.stringify(allIds));
    } catch {
      // ignore storage errors
    }
  };

  const handleRoleSwitch = (newRole: string) => {
    setActiveRole(newRole);
    setActiveRoleState(newRole);
    setShowRoleMenu(false);
    const target = getDefaultRouteForRole(newRole);
    router.push(target);
  };

  const handleLogout = async () => {
    try {
      await logoutSession();
    } catch {
      /* local session is cleared even if the API is unreachable */
    }
    router.push('/login');
  };

  const getResultIcon = (type: SearchResultItem['type']) => {
    switch (type) {
      case 'Student':
        return <GraduationCap className="w-3.5 h-3.5 text-sky-600" />;
      case 'Faculty':
        return <Users className="w-3.5 h-3.5 text-emerald-600" />;
      case 'Course':
        return <BookOpen className="w-3.5 h-3.5 text-indigo-600" />;
      case 'Notice':
        return <FileText className="w-3.5 h-3.5 text-amber-600" />;
    }
  };

  const collegeName = collegeSettings?.collegeName || user?.collegeName || 'College ERP';
  const collegeCode = collegeSettings?.collegeCode || user?.collegeCode || 'ERP';
  const activeSession = collegeSettings?.activeAcademicSession || '2026-2027';
  const statusText = user?.currentSemester ? `Semester ${user.currentSemester} Active` : 'Institutional Portal Active';

  return (
    <header
      ref={containerRef}
      className="min-h-[68px] bg-white border-b border-slate-200 px-3 sm:px-5 lg:px-7 flex items-center justify-between gap-2 sticky top-0 z-30"
    >
      {/* Left: Mobile Toggle & College Scoped Badge */}
      <div className="flex items-center gap-2 sm:gap-3 min-w-0 flex-1">
        <button
          onClick={onToggleSidebar}
          className="lg:hidden p-2 rounded-xl text-slate-600 hover:bg-slate-100 transition-colors"
          title="Toggle Navigation"
          aria-label="Toggle navigation"
        >
          <Layers className="w-5 h-5" />
        </button>

        <div className="flex items-center gap-2 sm:gap-2.5 min-w-0">
          <div className="w-8 h-8 sm:w-9 sm:h-9 shrink-0 rounded-xl bg-[#d7e4f8] flex items-center justify-center text-[#172d4e] font-black text-sm">
            <GraduationCap className="h-4 w-4" aria-hidden="true" />
          </div>
          <div className="min-w-0">
            <div className="flex items-center gap-1.5">
              <span className="font-bold text-slate-900 text-xs sm:text-sm tracking-tight truncate max-w-[35vw] sm:max-w-none">
                {collegeName}
              </span>
              <span className="hidden sm:inline-flex text-[10px] font-mono px-1.5 py-0.5 rounded bg-blue-50 text-blue-800 border border-blue-100 font-semibold">
                {collegeCode}
              </span>
              {accessibleColleges.length > 1 && (user?.roles || []).some((role) =>
                ['ROLE_SUPER_ADMIN', 'ROLE_TENANT_ADMIN', 'ROLE_ADMIN'].includes(role)
              ) && (
                <select
                  aria-label="Switch institute"
                  value={String(user?.collegeId || '')}
                  onChange={(event) => {
                    const selected = accessibleColleges.find((college) => String(college.id) === event.target.value);
                    if (!selected) return;
                    setActiveCollegeContext({ id: selected.id, code: selected.code, name: selected.name });
                    window.location.reload();
                  }}
                  className="max-w-32 rounded-md border border-slate-200 bg-white px-1.5 py-1 text-[10px] font-semibold text-slate-600"
                >
                  {accessibleColleges.map((college) => <option key={college.id} value={college.id}>{college.code} · {college.name}</option>)}
                </select>
              )}
            </div>
            <div className="hidden sm:flex items-center gap-2 text-[11px] text-slate-500">
              <span className="flex items-center gap-1">
                <Calendar className="w-3 h-3 text-slate-400" />
                Session {activeSession}
              </span>
              <span>•</span>
              <span className="text-emerald-600 font-medium flex items-center gap-0.5">
                <span className="w-1.5 h-1.5 rounded-full bg-emerald-500 animate-pulse"></span>
                {statusText}
              </span>
            </div>
          </div>
        </div>
      </div>

      {/* Center: Global Search */}
      <div className="hidden md:flex items-center flex-1 max-w-md mx-6">
        <div className="relative w-full">
          <Search className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            value={searchQuery}
            onFocus={() => {
              if (searchQuery.trim().length >= 2) setSearchOpen(true);
            }}
            onChange={(e) => {
              setSearchQuery(e.target.value);
              if (e.target.value.trim().length < 2) setSearchOpen(false);
            }}
            placeholder="Search roll number, course, faculty, or notices..."
            className="w-full pl-9 pr-8 py-2.5 bg-slate-50 border border-slate-200 rounded-lg text-sm text-slate-800 placeholder-slate-400 focus:outline-none focus:border-blue-500 focus:bg-white focus:ring-2 focus:ring-blue-100 transition-all"
          />
          {searchQuery && (
            <button
              type="button"
              onClick={() => {
                setSearchQuery('');
                setSearchResults([]);
                setSearchOpen(false);
              }}
              className="absolute right-2.5 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-600"
              aria-label="Clear search"
            >
              <X className="w-3.5 h-3.5" />
            </button>
          )}

          {searchOpen && (
            <div className="absolute left-0 right-0 mt-2 bg-white rounded-2xl shadow-xl border border-slate-200 p-2 z-50 max-h-80 overflow-y-auto">
              {searchLoading ? (
                <div className="flex items-center justify-center gap-2 py-4 text-xs text-slate-500">
                  <Loader2 className="w-4 h-4 animate-spin text-sky-600" />
                  <span>Searching records...</span>
                </div>
              ) : searchResults.length === 0 ? (
                <div className="py-4 px-3 text-center text-xs text-slate-500">
                  No matching students, faculty, courses, or notices for &ldquo;{searchQuery}&rdquo;.
                </div>
              ) : (
                <div className="space-y-1">
                  {searchResults.map((item) => (
                    <button
                      key={item.id}
                      type="button"
                      onClick={() => {
                        setSearchOpen(false);
                        router.push(item.route);
                      }}
                      className="w-full text-left px-3 py-2 rounded-xl hover:bg-slate-50 flex items-center gap-2.5 transition-colors"
                    >
                      <div className="w-7 h-7 rounded-lg bg-slate-100 flex items-center justify-center shrink-0">
                        {getResultIcon(item.type)}
                      </div>
                      <div className="min-w-0 flex-1">
                        <div className="text-xs font-semibold text-slate-800 truncate">{item.title}</div>
                        <div className="text-[11px] text-slate-500 truncate">{item.subtitle}</div>
                      </div>
                      <span className="text-[10px] font-semibold px-1.5 py-0.5 rounded bg-slate-100 text-slate-600 shrink-0">
                        {item.type}
                      </span>
                    </button>
                  ))}
                </div>
              )}
            </div>
          )}
        </div>
      </div>

      {/* Right Controls: Role Switcher, Notifications, User Menu */}
      <div className="flex items-center gap-1 sm:gap-3 shrink-0">
        <ThemeToggle compact />
        {/* Role Switcher (If multiple roles permitted) */}
        {switchableRoles.length > 1 && (
          <div className="relative">
            <button
              onClick={() => {
                setShowRoleMenu(!showRoleMenu);
                setShowNotifMenu(false);
                setShowUserMenu(false);
              }}
              className={`flex items-center gap-1.5 px-2.5 py-1.5 rounded-xl border text-xs font-semibold transition-all ${roleBadge.color}`}
            >
              <span>{roleBadge.icon}</span>
              <span className="hidden sm:inline">{roleBadge.label}</span>
              <ChevronDown className="w-3.5 h-3.5 opacity-70" />
            </button>

            {showRoleMenu && (
              <div className="absolute right-0 mt-2 w-64 bg-white rounded-2xl shadow-xl border border-slate-200 p-2 z-50 animate-in fade-in zoom-in-95">
                <div className="px-3 py-1.5 text-[10px] uppercase font-bold text-slate-400 tracking-wider">
                  Switch Active Portal Role
                </div>
                <div className="space-y-1 mt-1">
                  {switchableRoles.map((role) => {
                    const badge = ROLE_BADGES[role];
                    const isCurrent = activeRole === role;
                    return (
                      <button
                        key={role}
                        onClick={() => handleRoleSwitch(role)}
                        className={`w-full text-left px-3 py-2 rounded-xl text-xs font-medium flex items-center justify-between transition-colors ${
                          isCurrent
                            ? 'bg-slate-100 text-slate-900 font-bold'
                            : 'hover:bg-slate-50 text-slate-600'
                        }`}
                      >
                        <div className="flex items-center gap-2">
                          <span>{badge.icon}</span>
                          <span>{ROLE_LABELS[role]?.split('(')[0].trim() || role}</span>
                        </div>
                        {isCurrent && <CheckCircle2 className="w-3.5 h-3.5 text-sky-600" />}
                      </button>
                    );
                  })}
                </div>
              </div>
            )}
          </div>
        )}

        {/* Notifications Bell */}
        <div className="relative">
          <button
            onClick={() => {
              setShowNotifMenu(!showNotifMenu);
              setShowRoleMenu(false);
              setShowUserMenu(false);
            }}
            className="p-2 rounded-xl text-slate-600 hover:bg-slate-100 relative transition-colors"
            title="Notifications"
          >
            <Bell className="w-4 h-4" />
            {unreadNotices.length > 0 && (
              <span className="absolute top-1.5 right-1.5 w-2 h-2 rounded-full bg-rose-500 ring-2 ring-white"></span>
            )}
          </button>

          {showNotifMenu && (
            <div className="absolute right-0 mt-2 w-[calc(100vw-1rem)] max-w-80 bg-white rounded-2xl shadow-xl border border-slate-200 p-3 z-50">
              <div className="flex items-center justify-between pb-2 border-b border-slate-100">
                <span className="text-xs font-bold text-slate-800">
                  Institutional notices {unreadNotices.length > 0 ? `(${unreadNotices.length})` : ''}
                </span>
                {unreadNotices.length > 0 && (
                  <button
                    type="button"
                    onClick={handleMarkAllRead}
                    className="text-[10px] text-sky-600 hover:text-sky-700 font-semibold cursor-pointer"
                  >
                    Mark all read
                  </button>
                )}
              </div>
              <div className="space-y-2 mt-2 max-h-72 overflow-y-auto">
                {notices.length === 0 ? (
                  <div className="p-3 text-center text-xs text-slate-500">
                    No active notices or alerts right now.
                  </div>
                ) : (
                  notices.map((notice) => {
                    const isUnread = !readNoticeIds.includes(String(notice.publicId || notice.id));
                    return (
                      <button
                        key={notice.publicId || notice.id}
                        type="button"
                        onClick={() => {
                          setShowNotifMenu(false);
                          router.push('/notices');
                        }}
                        className={`w-full text-left p-2.5 rounded-xl border text-xs transition-colors ${
                          isUnread
                            ? 'bg-sky-50/70 border-sky-200 text-sky-900 hover:bg-sky-50'
                            : 'bg-slate-50/70 border-slate-100 text-slate-700 hover:bg-slate-100/70'
                        }`}
                      >
                        <div className="flex items-center justify-between gap-2">
                          <span className="font-semibold text-[11px] truncate">{notice.title}</span>
                          <span className="text-[9px] font-mono uppercase px-1.5 py-0.5 rounded bg-white/80 border border-slate-200 text-slate-600 shrink-0">
                            {notice.category}
                          </span>
                        </div>
                        <div className="text-[11px] text-slate-600 mt-0.5 line-clamp-2">{notice.content}</div>
                      </button>
                    );
                  })
                )}
              </div>
              <div className="pt-2 mt-2 border-t border-slate-100 flex justify-end">
                <button
                  type="button"
                  onClick={() => {
                    setShowNotifMenu(false);
                    router.push('/notices');
                  }}
                  className="text-[11px] font-semibold text-sky-600 hover:text-sky-700"
                >
                  Open Notices Board &rarr;
                </button>
              </div>
            </div>
          )}
        </div>

        {/* User Profile Avatar & Menu */}
        <div className="relative">
          <button
            onClick={() => {
              setShowUserMenu(!showUserMenu);
              setShowRoleMenu(false);
              setShowNotifMenu(false);
            }}
            className="flex items-center gap-2 p-1.5 rounded-xl hover:bg-slate-100 transition-colors"
          >
            <div className="w-8 h-8 rounded-xl bg-slate-800 text-white flex items-center justify-center font-bold text-xs">
              {user?.firstName ? user.firstName[0] : 'U'}
            </div>
            <div className="hidden sm:block text-left">
              <div className="text-xs font-bold text-slate-800 line-clamp-1">
                {user?.firstName ? `${user.firstName} ${user.lastName || ''}`.trim() : user?.username || 'User'}
              </div>
              <div className="text-[10px] text-slate-500 font-mono line-clamp-1">
                {user?.email || 'authenticated'}
              </div>
            </div>
            <ChevronDown className="w-3.5 h-3.5 text-slate-400 hidden sm:block" />
          </button>

          {showUserMenu && (
            <div className="absolute right-0 mt-2 w-[min(14rem,calc(100vw-1rem))] bg-white rounded-2xl shadow-xl border border-slate-200 p-2 z-50 animate-in fade-in zoom-in-95">
              <div className="p-2.5 bg-slate-50 rounded-xl mb-1.5">
                <div className="text-xs font-bold text-slate-900">
                  {user?.firstName} {user?.lastName}
                </div>
                <div className="text-[11px] font-mono text-slate-500 truncate">{user?.email}</div>
                <div className="mt-1 text-[10px] font-semibold text-sky-600 uppercase">
                  {user?.roles?.[0]?.replace('ROLE_', '')}
                </div>
              </div>

              <button
                onClick={handleLogout}
                className="w-full flex items-center gap-2 px-3 py-2 rounded-xl text-xs font-semibold text-rose-600 hover:bg-rose-50 transition-colors"
              >
                <LogOut className="w-4 h-4" />
                <span>Sign Out</span>
              </button>
            </div>
          )}
        </div>
      </div>
    </header>
  );
}
