import React from 'react';
import { render, screen } from '@testing-library/react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { MemoryRouter } from 'react-router-dom';
import { AuthContext } from '../context/AuthContext';
import { LanguageProvider } from '../context/LanguageContext';
import { AppLayout } from '../components/layout/AppLayout';
import { UserRole } from '../types';

describe('Shared Layout & Unified Header Across Roles', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    localStorage.clear();
  });

  const renderWithAuthAndLanguage = (
    user: { id: number; username: string; fullName: string; role: UserRole } | null,
    initialRoute: string = '/'
  ) => {
    const mockAuthValue = {
      user,
      token: user ? 'mock-token' : null,
      isAuthenticated: !!user,
      isLoading: false,
      isFarmer: user?.role === 'ROLE_FARMER',
      isExpert: user?.role === 'ROLE_EXPERT' || user?.role === 'ROLE_ADMIN',
      isAdmin: user?.role === 'ROLE_ADMIN',
      login: vi.fn(),
      register: vi.fn(),
      logout: vi.fn(),
    };

    return render(
      <MemoryRouter initialEntries={[initialRoute]}>
        <LanguageProvider>
          <AuthContext.Provider value={mockAuthValue}>
            <AppLayout>
              <div data-testid="page-content">Test Page Content</div>
            </AppLayout>
          </AuthContext.Provider>
        </LanguageProvider>
      </MemoryRouter>
    );
  };

  it('renders guest public header with brand, language toggle, and login/register', () => {
    renderWithAuthAndLanguage(null);

    // Common brand in header and footer
    expect(screen.getAllByText('PomeShield').length).toBeGreaterThan(0);
    expect(screen.getAllByText('Pomegranate Crop Health').length).toBeGreaterThan(0);

    // Guest actions
    expect(screen.getAllByRole('link', { name: /Log In/i }).length).toBeGreaterThan(0);
    expect(screen.getAllByRole('link', { name: /Register/i }).length).toBeGreaterThan(0);

    // Language toggle
    expect(screen.getByRole('button', { name: /मराठी/i })).toBeInTheDocument();

    // Authenticated links should not be present
    expect(screen.queryByRole('link', { name: /^New Scan$/i, hidden: true })).not.toBeInTheDocument();
    expect(screen.queryByRole('link', { name: /^Expert Review$/i, hidden: true })).not.toBeInTheDocument();
    expect(screen.queryByRole('link', { name: /^System Status$/i, hidden: true })).not.toBeInTheDocument();
  });

  it('renders shared header for FARMER role with farmer navigation and user badge', () => {
    renderWithAuthAndLanguage({
      id: 1,
      username: 'farmer_ramesh',
      fullName: 'Ramesh Patil',
      role: 'ROLE_FARMER',
    });

    // Brand and logo present
    expect(screen.getAllByText('PomeShield').length).toBeGreaterThan(0);

    // Farmer nav items present (query with hidden: true to support jsdom media query style)
    expect(screen.getByRole('link', { name: /^Dashboard$/i, hidden: true })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /^New Scan$/i, hidden: true })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /^Scan History$/i, hidden: true })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /^Advisory$/i, hidden: true })).toBeInTheDocument();

    // User name and Farmer role label present
    expect(screen.getByText('Ramesh Patil')).toBeInTheDocument();
    expect(screen.getByText('Farmer')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Log Out/i })).toBeInTheDocument();

    // Expert and Admin links hidden
    expect(screen.queryByRole('link', { name: /^Expert Review$/i, hidden: true })).not.toBeInTheDocument();
    expect(screen.queryByRole('link', { name: /^System Status$/i, hidden: true })).not.toBeInTheDocument();
  });

  it('renders shared header for EXPERT role including Expert Review navigation', () => {
    renderWithAuthAndLanguage({
      id: 2,
      username: 'expert_patil',
      fullName: 'Dr. Sunita Patil',
      role: 'ROLE_EXPERT',
    });

    // Brand and logo present
    expect(screen.getAllByText('PomeShield').length).toBeGreaterThan(0);

    // Nav items
    expect(screen.getByRole('link', { name: /^Dashboard$/i, hidden: true })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /^New Scan$/i, hidden: true })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /^Scan History$/i, hidden: true })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /^Advisory$/i, hidden: true })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /^Expert Review$/i, hidden: true })).toBeInTheDocument();

    // User details & badge
    expect(screen.getByText('Dr. Sunita Patil')).toBeInTheDocument();
    expect(screen.getByText('Agricultural Expert')).toBeInTheDocument();

    // Admin link hidden
    expect(screen.queryByRole('link', { name: /^System Status$/i, hidden: true })).not.toBeInTheDocument();
  });

  it('renders shared header for ADMIN role including System Status navigation', () => {
    renderWithAuthAndLanguage({
      id: 3,
      username: 'admin_user',
      fullName: 'Administrator Deshmukh',
      role: 'ROLE_ADMIN',
    });

    // Brand and logo present
    expect(screen.getAllByText('PomeShield').length).toBeGreaterThan(0);

    // Nav items: Admin has access to Expert Review & System Status
    expect(screen.getByRole('link', { name: /^Dashboard$/i, hidden: true })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /^New Scan$/i, hidden: true })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /^Advisory$/i, hidden: true })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /^Expert Review$/i, hidden: true })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /^System Status$/i, hidden: true })).toBeInTheDocument();

    // User details & badge
    expect(screen.getByText('Administrator Deshmukh')).toBeInTheDocument();
    expect(screen.getByText('Administrator')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Log Out/i })).toBeInTheDocument();
  });
});
