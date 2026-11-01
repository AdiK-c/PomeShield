# Pomegranate Advisory & Disease Diagnostic System — Frontend

A responsive, accessible, farmer-centric web application built with **React 19**, **TypeScript**, and **Vite** for the **Pomegranate Crop Disease Detection and Intelligent Advisory System**.

The application provides an intuitive interface for farmers to upload pomegranate fruit images, view dual-classifier diagnostic results (XGBoost vs. Ridge), inspect Grad-CAM explainability heatmaps, read bilingual agricultural advisory grounded in ICAR-NRCP recommendations, track scan history, and download official PDF health bulletins in both **English** and **Marathi (मराठी)**. It also includes an Agronomist Expert Review console for human-in-the-loop diagnostic verification.

---

## 1. Key Features

- **Bilingual Support (English & Marathi):** Seamless language switching with authentic Marathi translations and full Devanagari script support (`Noto Sans Devanagari`).
- **Drag-and-Drop Diagnostic Upload:** Instant client-side file validation (JPEG/PNG, maximum 10 MB limit) with real-time image previews.
- **Dual-Classifier Diagnostic Dashboard:**
  - **XGBoost Classifier:** Calibrated multiclass softprob probability (e.g., `94.2%`).
  - **Ridge Classifier:** Signed geometric distance to the decision hyperplane (`margin_gap`, e.g., `+1.84`). Explicitly differentiated from calibrated probabilities to uphold scientific integrity.
- **Uncertainty & Decision Gating:** Clear visual badges for `PREDICTION_ACCEPTED`, `REVIEW_REQUIRED`, `INVALID_INPUT`, and `MODEL_ERROR`.
- **Explainable AI (Grad-CAM):** Visual activation heatmaps highlighting regions of interest with explicit biological caveats.
- **Honest Severity Disclosure:** Displays `SEVERITY_UNAVAILABLE` with academic context explaining the necessity for pixel-level ground truth masks.
- **ICAR-NRCP Advisory Library:** Curated agricultural recommendations including organic, chemical, and cultural management practices with statutory chemical warning disclaimers.
- **Diagnostic PDF Health Bulletins:** One-click downloads of official A4 reports in English and Marathi streamed securely from the Spring Boot backend.
- **Agronomist Expert Review Workflow (`ROLE_EXPERT` / `ROLE_ADMIN`):** Review pending cases, inspect images, record determinations (`APPROVED`, `CORRECTED`, `REJECTED`), and log agronomic field notes.
- **Admin System Health Console (`ROLE_ADMIN`):** Live telemetry and capability probing.

---

## 2. Technology Stack

| Layer | Technology |
| :--- | :--- |
| **Framework** | [React 19](https://react.dev/) + [TypeScript 5.8](https://www.typescriptlang.org/) |
| **Build Tool** | [Vite 6](https://vitejs.dev/) (fast HMR & optimized production bundling) |
| **Motion & Animation** | [Framer Motion 14](https://www.framer.com/motion/) + Custom CSS Scanner Keyframes |
| **Routing** | [React Router 7](https://reactrouter.com/) (declarative role-based routing) |
| **HTTP Client** | [Axios](https://axios-http.com/) (JWT interceptors, 401 redirect loop protection, blob downloads) |
| **Icons** | [Lucide React](https://lucide.dev/) |
| **Styling** | Modern Glassmorphism & Forest Agricultural Palette (WCAG 2.1 AA accessible) |
| **Testing** | [Vitest](https://vitest.dev/) + [@testing-library/react](https://testing-library.com/) + [jsdom](https://github.com/jsdom/jsdom) (20/20 passing) |

---

## 3. Getting Started

### Prerequisites
- **Node.js:** v18.0.0 or higher (v24 LTS tested)
- **npm:** v9.0.0 or higher
- **Backend API:** Spring Boot running on `http://localhost:8080/api/v1`

### Installation
```bash
# Navigate to the frontend directory
cd frontend

# Install dependencies
npm install
```

### Environment Configuration
The application reads configuration from `.env`. A default `.env.example` is provided:

```bash
# Copy template if .env does not exist
cp .env.example .env
```

Default `.env` configuration:
```env
VITE_API_BASE_URL=http://localhost:8080/api/v1
```

### Running Locally (Development Mode)
```bash
npm run dev
```
The application will launch at `http://localhost:5173/`. Requests to `/api` are also proxied to `http://127.0.0.1:8080` via Vite development server configuration.

### Running Tests
The automated test suite runs in `vitest`:
```bash
# Run tests once
npm test

# Run tests in watch mode
npm run test -- --watch
```

### Production Build
```bash
npm run build
```
Builds optimized production assets to `dist/` with type checking. To preview the production bundle locally:
```bash
npm run preview
```

---

## 4. Application Routes & Role-Based Access Control (RBAC)

| Route | Access | Purpose |
| :--- | :--- | :--- |
| `/` | Public | Landing page with disease overview, dataset limitations, and quick actions |
| `/login` | Public | User authentication with preset demo account buttons |
| `/register` | Public | Farmer self-registration with password complexity validation |
| `/advisory-library` | Public | Standalone searchable encyclopedia of ICAR-NRCP disease management practices |
| `/dashboard` | `ROLE_FARMER` | Farmer summary dashboard showing total scans, accepted diagnoses, and recent activity |
| `/scan/new` | `ROLE_FARMER` | Image upload interface with client-side validation and live progress indicator |
| `/scans/:id` | `ROLE_FARMER`, `ROLE_EXPERT`, `ROLE_ADMIN` | Detailed diagnostic breakdown, Grad-CAM heatmap, advisory accordion, and PDF downloads |
| `/history` | `ROLE_FARMER` | Searchable scan history timeline with status filtering and quick actions |
| `/reviews` | `ROLE_EXPERT`, `ROLE_ADMIN` | Agronomist review queue showing pending diagnoses requiring expert evaluation |
| `/reviews/:id` | `ROLE_EXPERT`, `ROLE_ADMIN` | Expert case inspection, diagnosis correction, and field notes submission |
| `/admin` | `ROLE_ADMIN` | System capabilities and health status probe console |
| `*` | Public | 404 Not Found fallback |

---

## 5. Demo Accounts

For demonstration and testing purposes, the following seed accounts are pre-configured:

| Role | Username | Password | Access Scope |
| :--- | :--- | :--- | :--- |
| **Farmer** | `farmer_ramesh` | `FarmerPassword123!` | Dashboard, New Scan, Scan History, PDF Downloads |
| **Expert** | `expert_patil` | `ExpertPassword123!` | Expert Review Queue, Determination Submission, Diagnostic Views |
| **Admin** | `admin_user` | `AdminPassword123!` | System Capabilities, Infrastructure Health, Global Audit Trail |

---

## 6. Project Structure

```text
frontend/
├── public/                 # Static public assets
├── src/
│   ├── assets/             # Brand logos and iconography
│   ├── components/
│   │   └── common/
│   │       ├── Footer.tsx          # ICAR-NRCP attribution & statutory chemical warning
│   │       ├── Navbar.tsx          # Responsive navigation, role links & language toggle
│   │       ├── ProtectedRoute.tsx  # JWT authentication & RBAC route guard
│   │       └── StatusBadge.tsx     # Decision status badge (accepted, review, rejected)
│   ├── context/
│   │   ├── AuthContext.tsx         # JWT token management, user state & role helpers
│   │   └── LanguageContext.tsx     # English/Marathi i18n dictionary and toggle state
│   ├── pages/
│   │   ├── AdminPage.tsx           # Health and capability probe dashboard
│   │   ├── AdvisoryLibraryPage.tsx # Bilingual ICAR-NRCP advisory encyclopedia
│   │   ├── ExpertReviewDetailPage.tsx # Expert determination submission view
│   │   ├── ExpertReviewQueuePage.tsx  # Queue of scans flagged for agronomist review
│   │   ├── FarmerDashboard.tsx     # Scan metrics, recent scans & quick upload CTA
│   │   ├── LandingPage.tsx         # Project overview, 5 classes & methodology
│   │   ├── LoginPage.tsx           # Login form with quick demo user buttons
│   │   ├── NewScanPage.tsx         # Drag-and-drop image upload with live validation
│   │   ├── NotFoundPage.tsx        # 404 error page
│   │   ├── RegisterPage.tsx        # Farmer registration form
│   │   ├── ScanHistoryPage.tsx     # Searchable, filterable scan history
│   │   └── ScanResultsPage.tsx     # Dual metrics, Grad-CAM, advisory & PDF download
│   ├── services/
│   │   └── api.ts                  # Axios client, auth interceptors & endpoints
│   ├── test/
│   │   ├── auth.test.tsx           # Unit tests for login & register flows
│   │   ├── diagnostic_results.test.tsx # Diagnostic evaluation & PDF download tests
│   │   ├── expert_review.test.tsx  # Expert queue & determination submission tests
│   │   ├── navigation_rbac.test.tsx # Route protection and navigation tests
│   │   ├── scan_history.test.tsx   # History table rendering and filtering tests
│   │   └── scan_upload.test.tsx    # Drag-and-drop upload validation tests
│   ├── types/
│   │   └── index.ts                # TypeScript interfaces matching backend DTOs
│   ├── App.css                     # Component styling overrides
│   ├── App.tsx                     # Route definitions and application shell
│   ├── index.css                   # Design tokens, color system & base typography
│   └── main.tsx                    # React application entry point
├── .env.example            # Environment variable template
├── package.json            # Project dependencies and npm scripts
├── tsconfig.app.json       # TypeScript configuration for application sources
├── tsconfig.json           # Base TypeScript configuration
├── tsconfig.node.json      # TypeScript configuration for Node tooling
└── vite.config.ts          # Vite build configuration and Vitest runner setup
```
