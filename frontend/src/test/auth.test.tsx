import React from 'react';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { BrowserRouter } from 'react-router-dom';
import { AuthProvider, useAuth } from '../context/AuthContext';
import { LanguageProvider } from '../context/LanguageContext';
import { LoginPage } from '../pages/LoginPage';
import { RegisterPage } from '../pages/RegisterPage';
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

const renderWithProviders = (ui: React.ReactElement) => {
  return render(
    <BrowserRouter>
      <LanguageProvider>
        <AuthProvider>{ui}</AuthProvider>
      </LanguageProvider>
    </BrowserRouter>
  );
};

describe('Authentication and Registration Tests', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    localStorage.clear();
  });

  it('renders login form and rejects submission with empty inputs', async () => {
    renderWithProviders(<LoginPage />);

    expect(screen.getByRole('heading', { name: /Log In|लॉग इन/i })).toBeInTheDocument();
    const submitBtn = screen.getByRole('button', { name: /Log In|लॉग इन/i });

    fireEvent.click(submitBtn);
    expect(authApi.login).not.toHaveBeenCalled();
  });

  it('submits valid credentials and persists auth token', async () => {
    vi.mocked(authApi.login).mockResolvedValueOnce({
      token: 'mock-jwt-token-12345',
      tokenType: 'Bearer',
      expiresInHours: 24,
      user: {
        id: 1,
        username: 'farmer_ramesh',
        email: 'ramesh@example.com',
        fullName: 'Ramesh Patil',
        role: 'ROLE_FARMER',
        createdAt: new Date().toISOString(),
      },
    });

    renderWithProviders(<LoginPage />);

    const usernameInput = screen.getByLabelText(/Username|वापरकर्ता नाव/i);
    const passwordInput = screen.getByLabelText(/Password|पासवर्ड/i);
    const submitBtn = screen.getByRole('button', { name: /Log In|लॉग इन/i });

    fireEvent.change(usernameInput, { target: { value: 'farmer_ramesh' } });
    fireEvent.change(passwordInput, { target: { value: 'FarmerPassword123!' } });
    fireEvent.click(submitBtn);

    await waitFor(() => {
      expect(authApi.login).toHaveBeenCalledWith({
        username: 'farmer_ramesh',
        password: 'FarmerPassword123!',
      });
      expect(localStorage.getItem('pome_auth_token')).toBe('mock-jwt-token-12345');
    });
  });

  it('validates minimum password length in registration form', async () => {
    renderWithProviders(<RegisterPage />);

    expect(screen.getByRole('heading', { name: /Register|नोंदणी/i })).toBeInTheDocument();

    const fullNameInput = screen.getByLabelText(/Full Name|पूर्ण नाव/i);
    const usernameInput = screen.getByLabelText(/Username|वापरकर्ता नाव/i);
    const emailInput = screen.getByLabelText(/Email|ईमेल/i);
    const passwordInput = screen.getByLabelText(/Password/i);
    const submitBtn = screen.getByRole('button', { name: /Register|नोंदणी करा/i });

    fireEvent.change(fullNameInput, { target: { value: 'Suresh Patil' } });
    fireEvent.change(usernameInput, { target: { value: 'farmer_suresh' } });
    fireEvent.change(emailInput, { target: { value: 'suresh@example.com' } });
    fireEvent.change(passwordInput, { target: { value: 'short' } }); // < 8 characters

    fireEvent.click(submitBtn);

    await waitFor(() => {
      expect(screen.getByText(/Password must be at least 8 characters|किमान ८ अक्षरांचा/i)).toBeInTheDocument();
      expect(authApi.register).not.toHaveBeenCalled();
    });
  });

  it('fills verified demo account credentials when quick buttons are clicked', async () => {
    renderWithProviders(<LoginPage />);

    const farmerBtn = screen.getByRole('button', { name: /Farmer \(ramesh\)/i });
    const expertBtn = screen.getByRole('button', { name: /Expert \(dr\. sharma\)/i });
    const adminBtn = screen.getByRole('button', { name: /Admin \(system\)/i });

    expect(farmerBtn).toBeInTheDocument();
    expect(expertBtn).toBeInTheDocument();
    expect(adminBtn).toBeInTheDocument();

    const usernameInput = screen.getByLabelText(/Username|वापरकर्ता नाव/i) as HTMLInputElement;
    const passwordInput = screen.getByLabelText(/Password|पासवर्ड/i) as HTMLInputElement;

    fireEvent.click(farmerBtn);
    expect(usernameInput.value).toBe('farmer_ramesh');
    expect(passwordInput.value).toBe('Pomegranate@2026');

    fireEvent.click(expertBtn);
    expect(usernameInput.value).toBe('expert_sharma');
    expect(passwordInput.value).toBe('Pomegranate@2026');

    fireEvent.click(adminBtn);
    expect(usernameInput.value).toBe('admin_system');
    expect(passwordInput.value).toBe('Pomegranate@2026');
  });
});
