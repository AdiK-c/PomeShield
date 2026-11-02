import React from 'react';
import { render, screen, waitFor } from '@testing-library/react';
import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest';
import { MemoryRouter, Routes, Route } from 'react-router-dom';
import { getActiveDemoRole, isDemoModeActive } from '../utils/demoMode';
import { AuthProvider, useAuth } from '../context/AuthContext';
import { ProtectedRoute } from '../components/common/ProtectedRoute';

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

const AuthStateConsumer: React.FC = () => {
  const { user, token, isAuthenticated, isLoading } = useAuth();
  return (
    <div>
      <div data-testid="is-loading">{String(isLoading)}</div>
      <div data-testid="is-auth">{String(isAuthenticated)}</div>
      <div data-testid="user-role">{user ? user.role : 'none'}</div>
      <div data-testid="token">{token || 'none'}</div>
    </div>
  );
};

describe('Demo Mode & Production Isolation Guard Tests', () => {
  const originalLocation = window.location;

  beforeEach(() => {
    localStorage.clear();
    delete (window as any).location;
    window.location = {
      ...originalLocation,
      search: '',
    } as any;
  });

  afterEach(() => {
    window.location = originalLocation;
    vi.unstubAllEnvs();
  });

  it('allows demo role in development/test environment when query param is present', () => {
    window.location.search = '?demoRole=farmer';
    expect(getActiveDemoRole()).toBe('farmer');
    expect(isDemoModeActive()).toBe(true);
  });

  it('recognizes all supported demo roles in development', () => {
    window.location.search = '?demoRole=seller';
    expect(getActiveDemoRole()).toBe('seller');

    window.location.search = '?demoRole=expert';
    expect(getActiveDemoRole()).toBe('expert');

    window.location.search = '?demoRole=admin';
    expect(getActiveDemoRole()).toBe('admin');
  });

  it('rejects unknown or invalid demo roles even in development', () => {
    window.location.search = '?demoRole=superhacker';
    expect(getActiveDemoRole()).toBeNull();
    expect(isDemoModeActive()).toBe(false);
  });

  it('returns null when no query parameter is provided', () => {
    window.location.search = '';
    expect(getActiveDemoRole()).toBeNull();
    expect(isDemoModeActive()).toBe(false);
  });

  it('strictly blocks demo activation in production unconditionally', () => {
    window.location.search = '?demoRole=admin';

    // Simulate production environment
    vi.stubEnv('PROD', true as any);
    vi.stubEnv('DEV', false as any);

    // Guard MUST return null unconditionally
    expect(getActiveDemoRole()).toBeNull();
    expect(isDemoModeActive()).toBe(false);
  });

  it('strictly rejects demo activation in production even when VITE_ENABLE_DEMO_FIXTURES=true', () => {
    window.location.search = '?demoRole=admin';

    // Even if an attacker or environment injects VITE_ENABLE_DEMO_FIXTURES=true
    vi.stubEnv('PROD', true as any);
    vi.stubEnv('DEV', false as any);
    vi.stubEnv('VITE_ENABLE_DEMO_FIXTURES', 'true');

    // Must still return null because PROD is true
    expect(getActiveDemoRole()).toBeNull();
    expect(isDemoModeActive()).toBe(false);
  });

  it('verifies AuthContext strictly blocks demo authentication in production', async () => {
    window.location.search = '?demoRole=farmer';

    // Force production environment
    vi.stubEnv('PROD', true as any);
    vi.stubEnv('DEV', false as any);
    vi.stubEnv('VITE_ENABLE_DEMO_FIXTURES', 'true');

    render(
      <MemoryRouter>
        <AuthProvider>
          <AuthStateConsumer />
        </AuthProvider>
      </MemoryRouter>
    );

    // User must NOT be authenticated via demo fixture in production
    await waitFor(() => {
      expect(screen.getByTestId('is-auth').textContent).toBe('false');
      expect(screen.getByTestId('user-role').textContent).toBe('none');
      expect(screen.getByTestId('token').textContent).toBe('none');
    });
  });

  it('verifies ProtectedRoute redirects to /login when accessed with ?demoRole in production', async () => {
    window.location.search = '?demoRole=admin';

    // Force production environment
    vi.stubEnv('PROD', true as any);
    vi.stubEnv('DEV', false as any);

    render(
      <MemoryRouter initialEntries={['/admin/capabilities']}>
        <AuthProvider>
          <Routes>
            <Route
              path="/admin/capabilities"
              element={
                <ProtectedRoute allowedRoles={['ROLE_ADMIN']}>
                  <div data-testid="protected-admin-content">Admin Secret Operations</div>
                </ProtectedRoute>
              }
            />
            <Route path="/login" element={<div data-testid="login-page">Login Page Destination</div>} />
          </Routes>
        </AuthProvider>
      </MemoryRouter>
    );

    // Protected content must NOT be rendered; user must be redirected to /login
    await waitFor(() => {
      expect(screen.queryByTestId('protected-admin-content')).not.toBeInTheDocument();
      expect(screen.getByTestId('login-page')).toBeInTheDocument();
    });
  });
});
