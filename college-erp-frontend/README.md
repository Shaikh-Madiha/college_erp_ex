# College ERP - Frontend Web Portal

Modern web portal for the **All-in-One College ERP Platform**, built with **Next.js 14 (App Router)**, **React 18**, **TypeScript**, and **Tailwind CSS**.

---

## 🏛️ Architecture & Folder Structure

```
college-erp-frontend/
├── src/
│   ├── app/                         # Next.js App Router Pages
│   │   ├── layout.tsx               # Root Layout with Font & Metadata
│   │   ├── page.tsx                 # Public Landing Page & Redirection
│   │   ├── (auth)/
│   │   │   └── login/page.tsx       # Institutional Sign-In with Demo Credentials
│   │   └── (dashboard)/
│   │       ├── layout.tsx           # Persistent Sidebar + Navbar Layout
│   │       ├── dashboard/page.tsx   # Institutional KPI Overview & System Health
│   │       ├── admin/page.tsx       # Academic Department CRUD Console
│   │       ├── student/page.tsx     # Student Courses, Attendance & Hall Tickets
│   │       └── faculty/page.tsx     # Faculty Daily Schedule & Attendance Marking
│   ├── components/
│   │   ├── ui/                      # Base Design System (Button, Card, Badge, etc.)
│   │   └── shared/                  # Composite UI (Sidebar, Navbar, DataTable)
│   ├── lib/
│   │   ├── api.ts                   # Axios HTTP client with Bearer auth & auto 401 refresh
│   │   ├── auth.ts                  # Secure Cookie Session Manager
│   │   ├── constants.ts             # App constants, API endpoints, role routes
│   │   └── utils.ts                 # Tailwind cn utility
│   ├── types/                       # TypeScript contracts (ApiResponse, User, Roles)
│   ├── styles/                      # Tailwind globals.css
│   └── middleware.ts                # Next.js Edge route guard protecting dashboard routes
├── next.config.mjs                  # Standalone output mode & OWASP HTTP Security Headers
├── tailwind.config.ts               # Custom styling tokens
├── tsconfig.json                    # Strict TypeScript configuration
└── Dockerfile                       # Multi-stage optimized standalone Dockerfile
```

---

## 🔒 Security Best Practices Implemented

1. **Edge Middleware Route Protection (`src/middleware.ts`)**:
   - Intercepts requests to `/dashboard/*`, `/admin/*`, `/faculty/*`, `/student/*`.
   - Validates existence of authentication token; redirects unauthorized traffic to `/login?returnUrl=...`.
2. **HTTP Security Headers (`next.config.mjs`)**:
   - `Content-Security-Policy`: Restricts unauthorized script and frame injection.
   - `X-Frame-Options: DENY`: Prevents clickjacking attacks.
   - `X-Content-Type-Options: nosniff`: Prevents MIME confusion attacks.
   - `Referrer-Policy: strict-origin-when-cross-origin`: Minimizes referrer leakage.
   - `Permissions-Policy`: Restricts camera, microphone, and geolocation.
   - `Strict-Transport-Security (HSTS)`: Forces HTTPS communication.
   - `poweredByHeader: false`: Removes framework fingerprinting.
3. **Transparent Token Rotation & Error Envelope (`src/lib/api.ts`)**:
   - Attaches short-lived JWT token to request headers.
   - Automatically catches `401 Unauthorized`, pauses incoming requests in an asynchronous queue, issues a rotating refresh token request, and retries original requests seamlessly.
4. **Cookie Security (`src/lib/auth.ts`)**:
   - Authentication tokens stored with `SameSite=Lax` and `Secure=true` in production to mitigate CSRF attacks.

---

## 🚀 Getting Started

### Prerequisites
- **Node.js 18+** (recommended v20 LTS or v24)
- **npm** or **yarn** / **pnpm**

### Development
1. Install dependencies:
   ```bash
   npm install
   ```
2. Configure local environment:
   ```bash
   cp .env.example .env.local
   ```
3. Start development server:
   ```bash
   npm run dev
   ```
4. Open [http://localhost:3000](http://localhost:3000) in your browser.

### Production Build
```bash
npm run build
npm run start
```
*Note: Next.js is configured with `output: 'standalone'` for ultra-lightweight Docker production deployment.*
