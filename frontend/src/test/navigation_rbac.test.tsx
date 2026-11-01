import React from 'react';
import { render, screen, waitFor } from '@testing-library/react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { MemoryRouter, Routes, Route } from 'react-router-dom';
import { AuthProvider } from '../context/AuthContext';
import { LanguageProvider } from '../context/LanguageContext';
import { Navbar } from '../components/common/Navbar';
import { ProtectedRoute } from '../components/common/ProtectedRoute';
import { authApi } from '../services/api';

vi.mock('../services/api', () => ({
  authApi: {
    login: vi.fn(),
    register: vi.fn(),
    getMe: vi.fn(),
  },
  apiClient: {
    interceptors: {
      request: { use: vi.fn() },
      response: { use: vi.fn() },
    },
  },
}));

describe('Navigation and RBAC Tests', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    localStorage.clear();
  });

  it('renders public guest navigation links without authenticated items', () => {
    render(
      <MemoryRouter initialEntries={['/']}>
        <LanguageProvider>
          <AuthProvider>
            <Navbar />
          </AuthProvider>
        </LanguageProvider>
      </MemoryRouter>
    );

    expect(screen.getByRole('link', { name: /Log In|लॉग इन/i })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /Register|नोंदणी करा/i })).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: /New Scan|New Disease Scan|नवीन/i, hidden: true })).not.toBeInTheDocument();
    expect(screen.queryByRole('link', { name: /Expert (Review|Triage)|तज्ज्ञ/i, hidden: true })).not.toBeInTheDocument();
  });

  it('renders farmer navigation links and hides expert triage', async () => {
    localStorage.setItem('pome_auth_token', 'valid-farmer-token');
    localStorage.setItem(
      'pome_auth_user',
      JSON.stringify({
        id: 1,
        username: 'farmer_ramesh',
        fullName: 'Ramesh Patil',
        role: 'ROLE_FARMER',
      })
    );
    vi.mocked(authApi.getMe).mockResolvedValueOnce({
      id: 1,
      username: 'farmer_ramesh',
      fullName: 'Ramesh Patil',
      email: 'ramesh@example.com',
      role: 'ROLE_FARMER',
      createdAt: new Date().toISOString(),
    });

    render(
      <MemoryRouter initialEntries={['/']}>
        <LanguageProvider>
          <AuthProvider>
            <Navbar />
          </AuthProvider>
        </LanguageProvider>
      </MemoryRouter>
    );

    await waitFor(() => {
      expect(screen.getByRole('button', { name: /Log Out|बाहेर पडा/i })).toBeInTheDocument();
      expect(screen.queryByRole('link', { name: /Expert (Review|Triage)|तज्ज्ञ/i, hidden: true })).not.toBeInTheDocument();
    });
  });

  it('renders expert triage link when user has ROLE_EXPERT', async () => {
    localStorage.setItem('pome_auth_token', 'valid-expert-token');
    localStorage.setItem(
      'pome_auth_user',
      JSON.stringify({
        id: 2,
        username: 'expert_patil',
        fullName: 'Dr. Patil',
        role: 'ROLE_EXPERT',
      })
    );
    vi.mocked(authApi.getMe).mockResolvedValueOnce({
      id: 2,
      username: 'expert_patil',
      fullName: 'Dr. Patil',
      email: 'patil@example.com',
      role: 'ROLE_EXPERT',
      createdAt: new Date().toISOString(),
    });

    render(
      <MemoryRouter initialEntries={['/']}>
        <LanguageProvider>
          <AuthProvider>
            <Navbar />
          </AuthProvider>
        </LanguageProvider>
      </MemoryRouter>
    );

    await waitFor(() => {
      expect(screen.getByRole('link', { name: /Expert (Review|Triage)|तज्ज्ञ/i, hidden: true })).toBeInTheDocument();
    });
  });

  it('blocks farmer from accessing expert-only protected route', async () => {
    localStorage.setItem('pome_auth_token', 'valid-farmer-token');
    localStorage.setItem(
      'pome_auth_user',
      JSON.stringify({
        id: 1,
        username: 'farmer_ramesh',
        role: 'ROLE_FARMER',
      })
    );
    vi.mocked(authApi.getMe).mockResolvedValueOnce({
      id: 1,
      username: 'farmer_ramesh',
      email: 'ramesh@example.com',
      fullName: 'Ramesh',
      role: 'ROLE_FARMER',
      createdAt: new Date().toISOString(),
    });

    render(
      <MemoryRouter initialEntries={['/expert/reviews']}>
        <LanguageProvider>
          <AuthProvider>
            <Routes>
              <Route
                path="/expert/reviews"
                element={
                  <ProtectedRoute allowedRoles={['ROLE_EXPERT', 'ROLE_ADMIN']}>
                    <div>Secret Expert Queue</div>
                  </ProtectedRoute>
                }
              />
            </Routes>
          </AuthProvider>
        </LanguageProvider>
      </MemoryRouter>
    );

    await waitFor(() => {
      expect(screen.getByText(/Access Restricted/i)).toBeInTheDocument();
      expect(screen.queryByText(/Secret Expert Queue/i)).not.toBeInTheDocument();
    });
  });
});
