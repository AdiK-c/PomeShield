import React from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import { LanguageProvider } from './context/LanguageContext';
import { AppLayout } from './components/layout';
import { ProtectedRoute } from './components/common/ProtectedRoute';

import { LandingPage } from './pages/LandingPage';
import { LoginPage } from './pages/LoginPage';
import { RegisterPage } from './pages/RegisterPage';
import { FarmerDashboard } from './pages/FarmerDashboard';
import { NewScanPage } from './pages/NewScanPage';
import { ScanResultsPage } from './pages/ScanResultsPage';
import { ScanHistoryPage } from './pages/ScanHistoryPage';
import { AdvisoryLibraryPage } from './pages/AdvisoryLibraryPage';
import { ExpertReviewQueuePage } from './pages/ExpertReviewQueuePage';
import { ExpertReviewDetailPage } from './pages/ExpertReviewDetailPage';
import { AdminPage } from './pages/AdminPage';
import { MarketplaceCatalogPage } from './pages/MarketplaceCatalogPage';
import { TreatmentRequestsPage } from './pages/TreatmentRequestsPage';
import { OrderHistoryPage } from './pages/OrderHistoryPage';
import { SellerPortalPage } from './pages/SellerPortalPage';
import { AdminMarketplacePage } from './pages/AdminMarketplacePage';
import { FarmerProfilePage } from './pages/FarmerProfilePage';
import { NotificationHistoryPage } from './pages/NotificationHistoryPage';
import { NotFoundPage } from './pages/NotFoundPage';

export const App: React.FC = () => {
  return (
    <BrowserRouter>
      <LanguageProvider>
        <AuthProvider>
          <AppLayout>
            <Routes>
              {/* Public Routes */}
              <Route path="/" element={<LandingPage />} />
              <Route path="/login" element={<LoginPage />} />
              <Route path="/register" element={<RegisterPage />} />
              <Route path="/advisory" element={<AdvisoryLibraryPage />} />
              <Route path="/advisory-library" element={<Navigate to="/advisory" replace />} />
              <Route path="/scan/new" element={<Navigate to="/scan" replace />} />
              <Route path="/reviews" element={<Navigate to="/expert/reviews" replace />} />
              <Route path="/admin" element={<Navigate to="/admin/capabilities" replace />} />

              {/* Farmer & Authenticated Routes */}
              <Route
                path="/marketplace"
                element={<MarketplaceCatalogPage />}
              />
              <Route
                path="/treatment-requests"
                element={
                  <ProtectedRoute>
                    <TreatmentRequestsPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/orders"
                element={
                  <ProtectedRoute>
                    <OrderHistoryPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/seller/portal"
                element={
                  <ProtectedRoute>
                    <SellerPortalPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/dashboard"
                element={
                  <ProtectedRoute>
                    <FarmerDashboard />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/profile"
                element={
                  <ProtectedRoute>
                    <FarmerProfilePage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/notifications"
                element={
                  <ProtectedRoute>
                    <NotificationHistoryPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/scan"
                element={
                  <ProtectedRoute>
                    <NewScanPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/scans/:id"
                element={
                  <ProtectedRoute>
                    <ScanResultsPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/history"
                element={
                  <ProtectedRoute>
                    <ScanHistoryPage />
                  </ProtectedRoute>
                }
              />

              {/* Expert & Admin Workflows */}
              <Route
                path="/expert/reviews"
                element={
                  <ProtectedRoute allowedRoles={['ROLE_EXPERT', 'ROLE_ADMIN']}>
                    <ExpertReviewQueuePage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/expert/reviews/:id"
                element={
                  <ProtectedRoute allowedRoles={['ROLE_EXPERT', 'ROLE_ADMIN']}>
                    <ExpertReviewDetailPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/admin/capabilities"
                element={
                  <ProtectedRoute allowedRoles={['ROLE_ADMIN']}>
                    <AdminPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/admin/marketplace"
                element={
                  <ProtectedRoute allowedRoles={['ROLE_ADMIN']}>
                    <AdminMarketplacePage />
                  </ProtectedRoute>
                }
              />

              {/* 404 Catch-All */}
              <Route path="*" element={<NotFoundPage />} />
            </Routes>
          </AppLayout>
        </AuthProvider>
      </LanguageProvider>
    </BrowserRouter>
  );
};

export default App;
