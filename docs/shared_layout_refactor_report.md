# PomeShield — Shared Design System and Unified Role-Based Application Layout Refactor Report

**Project:** PomeShield — Pomegranate Crop Disease Detection and Intelligent Advisory System<br>
**Refactor Phase:** Shared Application Shell & Design System Consolidation<br>
**Target Roles:** `ROLE_FARMER`, `ROLE_EXPERT`, `ROLE_ADMIN`<br>
**Date:** October 28, 2026<br>
**Status:** **COMPLETED** (All tests passing: 25/25, Production build: Clean)

---

## 1. Executive Summary

Previously, the application rendered inconsistent navigation bars, header elements, typography, and page layout wrappers across roles. Farmer, Expert, and Admin views contained isolated styling patterns, disparate header heights, and scattered profile/language toggle implementations.

This refactoring consolidated the entire frontend into a **single, reusable application shell** adhering to the dark forest-green visual identity of PomeShield. All authenticated and public pages now use the unified header, centralized role-based navigation model, shared user profile badge with responsive role badges, standardized language selector, page container, and dashboard hero components.

---

## 2. Components Consolidated and Architecture

| Component | File Path | Scope & Responsibility | Replaces / Consolidates |
| :--- | :--- | :--- | :--- |
| `AppLayout` | `src/components/layout/AppLayout.tsx` | Top-level application shell providing sticky `AppHeader`, flex container `main-content`, and consistent `AppFooter`. | Fragmented layout wrappers across individual routes in `App.tsx`. |
| `AppHeader` | `src/components/layout/AppHeader.tsx` | Unified 68px sticky glassmorphic header (`rgba(4, 15, 8, 0.94)`, `backdrop-filter: blur(16px)`). Encapsulates brand logo, primary desktop nav, language selector, user profile badge, and mobile drawer toggle. | Legacy `Navbar.tsx` (now a backward-compatible wrapper delegating to `AppHeader`). |
| `AppNavigation` | `src/components/layout/AppNavigation.tsx` | Data-driven navigation component reading the declarative `APP_NAVIGATION_ITEMS` registry and rendering authorized links based on `user.role`. | Hardcoded inline role conditionals in legacy navbar. |
| `UserProfile` | `src/components/layout/UserProfile.tsx` | Standardized user metadata pill displaying full name or username, color-coded role badge (`Farmer` green, `Agricultural Expert` amber, `Administrator` sky-blue), and red logout button. | Ad-hoc user badges and disjointed logout buttons. |
| `LanguageSelector` | `src/components/layout/LanguageSelector.tsx` | Pill toggle switching between English and Marathi (`मराठी`), with Lucide `Globe` icon and accessible hover/focus states. | Repetitive inline language buttons. |
| `AppFooter` | `src/components/layout/AppFooter.tsx` | Reusable footer wrapper integrating ICAR-NRCP attribution and statutory agricultural chemical disclaimers. | Direct duplicate footer inclusions. |
| `PageContainer` | `src/components/layout/PageContainer.tsx` | Standardized page container with consistent horizontal padding (`padding: 2rem 1.25rem 3rem`) and max-width clamping (`1240px` default, customizable for forms). | Inconsistent `.container` styling and padding across views. |
| `DashboardHero` | `src/components/layout/DashboardHero.tsx` | Reusable emerald gradient hero banner with status indicator dot, uppercase badge label, responsive heading, subtitle, and action buttons. | Disparate banner styles across Farmer, Expert, and Admin pages. |

---

## 3. Data-Driven Role-Based Navigation Configuration

All primary navigation is centralized in `APP_NAVIGATION_ITEMS` in `src/components/layout/AppNavigation.tsx`:

```typescript
export const APP_NAVIGATION_ITEMS: NavItemConfig[] = [
  { key: 'home', to: '/', labelKey: 'home', icon: Home, exact: true },
  { key: 'dashboard', to: '/dashboard', labelKey: 'dashboard', icon: LayoutDashboard, authRequired: true },
  { key: 'scan', to: '/scan', labelKey: 'newScan', icon: Scan, authRequired: true },
  { key: 'history', to: '/history', labelKey: 'scanHistory', icon: History, authRequired: true },
  { key: 'advisory', to: '/advisory', labelKey: 'advisoryLibrary', icon: BookOpen },
  { key: 'expert-review', to: '/expert/reviews', labelKey: 'expertReview', icon: ClipboardCheck, authRequired: true, requiredRoles: ['ROLE_EXPERT', 'ROLE_ADMIN'] },
  { key: 'admin-capabilities', to: '/admin/capabilities', labelKey: 'systemHealth', icon: ShieldAlert, authRequired: true, requiredRoles: ['ROLE_ADMIN'] },
];
```

### Navigation Behavior by Role:

| Navigation Item | Public / Guest | FARMER (`ROLE_FARMER`) | EXPERT (`ROLE_EXPERT`) | ADMIN (`ROLE_ADMIN`) |
| :--- | :---: | :---: | :---: | :---: |
| **Home** (`/`) | Visible | Visible | Visible | Visible |
| **Dashboard** (`/dashboard`) | Hidden | Visible | Visible | Visible |
| **New Scan** (`/scan`) | Hidden | Visible | Visible | Visible |
| **Scan History** (`/history`) | Hidden | Visible | Visible | Visible |
| **Advisory Library** (`/advisory`) | Visible | Visible | Visible | Visible |
| **Expert Review** (`/expert/reviews`) | Hidden | **Hidden** | **Visible** | **Visible** |
| **System Status** (`/admin/capabilities`) | Hidden | **Hidden** | **Hidden** | **Visible** |
| **User Profile & Logout** | Hidden (Shows Log In & Register) | Visible (`Farmer`) | Visible (`Agricultural Expert`) | Visible (`Administrator`) |

---

## 4. Authorization & Security Checks Preserved

1. **Defense in Depth:** Frontend navigation hiding is strictly treated as UX presentation, never as authorization.
2. **Client-side Route Guards:** `ProtectedRoute.tsx` enforces `allowedRoles` for sensitive routes (`/expert/reviews`, `/admin/capabilities`). Unauthorized users attempting direct URL access are stopped and presented with an access-denied shield.
3. **Backend Enforcement:** The Spring Boot backend independently enforces stateless JWT authentication and `hasRole('ROLE_EXPERT')` / `hasRole('ROLE_ADMIN')` via Spring Security 6 on all REST endpoints.
4. **Data Isolation:** User names and roles are retrieved from authenticated sessions (`pome_auth_user` and `GET /api/v1/auth/me`), never hardcoded or inferred from display strings.

---

## 5. Viewport & Responsive Verification

| Viewport | Dimensions | Elements Tested | Verification Result |
| :--- | :--- | :--- | :--- |
| **Desktop** | 1440 x 900 | Sticky 68px header, brand, desktop navigation links with active indicators, language toggle, user badge, logout. | **PASS** |
| **Laptop** | 1280 x 800 | Navigation links properly spaced without wrapping, hero banners aligned, cards grid correctly. | **PASS** |
| **Tablet** | 768 x 1024 | Breakpoint triggered: Desktop nav collapses into mobile hamburger button; header stays intact without horizontal overflow. | **PASS** |
| **Mobile** | 390 x 844 | Touch targets $\ge 44\text{px}$, brand text scales gracefully, drawer expands smoothly with full navigation and language toggle. | **PASS** |

---

## 6. Verification Results by Role & Workflow

| Role / Feature | Check Description | Result | Evidence / Notes |
| :--- | :--- | :--- | :--- |
| **FARMER** | Shared header rendered with identical 68px height & logo | **PASS** | Verified in `shared_layout.test.tsx` and live dev server. |
| **FARMER** | Only authorized items appear (`Dashboard`, `New Scan`, `Scan History`, `Advisory`) | **PASS** | Expert Review and System Status hidden. |
| **FARMER** | Dynamic user name and `Farmer` role label loaded from session | **PASS** | Rendered via `UserProfile.tsx`. |
| **EXPERT** | Shared header rendered with identical styling & logo | **PASS** | Verified in `shared_layout.test.tsx`. |
| **EXPERT** | `Expert Review` link visible in header | **PASS** | Route to `/expert/reviews` rendered with clipboard icon. |
| **EXPERT** | Dynamic user name and `Agricultural Expert` role label loaded from session | **PASS** | Color-coded amber badge rendered via `UserProfile.tsx`. |
| **ADMIN** | Shared header rendered with identical styling & logo | **PASS** | Verified in `shared_layout.test.tsx`. |
| **ADMIN** | `System Status` and `Expert Review` links visible in header | **PASS** | Route to `/admin/capabilities` rendered with shield icon. |
| **ADMIN** | Dynamic user name and `Administrator` role label loaded from session | **PASS** | Color-coded sky-blue badge rendered via `UserProfile.tsx`. |
| **All Roles** | Language selector toggles English $\leftrightarrow$ Marathi across all views | **PASS** | Instant context toggle with Devanagari font rendering. |
| **All Roles** | Logout clears JWT token and redirects to `/login` | **PASS** | Verified in `auth.test.tsx` and `shared_layout.test.tsx`. |
| **Security** | Direct access to restricted pages remains blocked | **PASS** | Verified in `navigation_rbac.test.tsx`. |

---

## 7. Screenshots Captured

The following screenshots were captured at identical viewports and archived in `docs/screenshots/`:

1. **Farmer Dashboard Shared Layout:** `docs/screenshots/farmer_dashboard_shared_layout.png` (1440 x 900)
2. **Expert Review Shared Layout:** `docs/screenshots/expert_review_shared_layout.png` (1440 x 900)
3. **Admin Capabilities Shared Layout:** `docs/screenshots/admin_capabilities_shared_layout.png` (1440 x 900)
4. **Tablet Shared Layout:** `docs/screenshots/shared_layout_tablet_768.png` (768 x 1024)
5. **Mobile Shared Layout:** `docs/screenshots/shared_layout_mobile_390.png` (390 x 844)

---

## 8. Test and Build Verification

```text
> vitest run
 Test Files  8 passed (8)
      Tests  25 passed (25)
   Duration  2.88s

> tsc -b && vite build
✓ 2030 modules transformed.
dist/index.html                   0.65 kB │ gzip:   0.40 kB
dist/assets/index-2lTgyjJE.css   11.22 kB │ gzip:   3.08 kB
dist/assets/index-DGX6Oig6.js   483.47 kB │ gzip: 140.94 kB
✓ built in 446ms
```

### Remaining Defects / Blockers
None. All components, navigation links, and layout elements adhere to the unified design system.
