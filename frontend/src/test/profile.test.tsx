import React from 'react';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { BrowserRouter } from 'react-router-dom';
import { AuthProvider } from '../context/AuthContext';
import { LanguageProvider } from '../context/LanguageContext';
import { FarmerProfilePage } from '../pages/FarmerProfilePage';
import { authApi, scanApi } from '../services/api';
import { marketplaceService } from '../services/marketplaceService';

vi.mock('../services/marketplaceService', () => ({
  marketplaceService: {
    getFarmerTreatmentRequests: vi.fn(),
    getFarmerOrders: vi.fn(),
  },
}));

vi.mock('../services/api', () => ({
  authApi: {
    login: vi.fn(),
    register: vi.fn(),
    getMe: vi.fn(),
    updateMe: vi.fn(),
    changePassword: vi.fn(),
  },
  scanApi: {
    getScans: vi.fn(),
  },
  apiClient: {
    interceptors: {
      request: { use: vi.fn() },
      response: { use: vi.fn() },
    },
  },
}));

const mockUser = {
  id: 1,
  username: 'farmer_ramesh',
  email: 'ramesh@example.com',
  fullName: 'Ramesh Patil',
  phoneNumber: '+919876543210',
  preferredLanguage: 'en' as const,
  role: 'ROLE_FARMER' as const,
  createdAt: '2026-01-15T10:00:00Z',
};

const renderProfile = () => {
  return render(
    <BrowserRouter>
      <LanguageProvider>
        <AuthProvider>
          <FarmerProfilePage />
        </AuthProvider>
      </LanguageProvider>
    </BrowserRouter>
  );
};

describe('FarmerProfilePage and Profile Management Tests', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    localStorage.clear();
    localStorage.setItem('pome_auth_token', 'mock-test-token');
    localStorage.setItem('pome_auth_user', JSON.stringify(mockUser));

    vi.mocked(authApi.getMe).mockResolvedValue(mockUser);
    vi.mocked(scanApi.getScans).mockResolvedValue([
      { scanId: 101, status: 'COMPLETED', organType: 'FRUIT', scannedAt: '2026-03-01T10:00:00Z' } as any,
      { scanId: 102, status: 'COMPLETED', organType: 'LEAF', scannedAt: '2026-03-02T10:00:00Z' } as any,
    ]);
    vi.mocked(marketplaceService.getFarmerTreatmentRequests).mockResolvedValue([
      { id: 201, title: 'Blight spray needed' } as any,
    ]);
    vi.mocked(marketplaceService.getFarmerOrders).mockResolvedValue([
      { id: 301, orderNumber: 'ORD-101' } as any,
    ]);
  });

  it('renders profile cards with initial farmer details and activity statistics', async () => {
    renderProfile();

    // Verify User Info
    expect(await screen.findByText('Ramesh Patil')).toBeInTheDocument();
    expect(screen.getByDisplayValue('farmer_ramesh')).toBeInTheDocument();
    expect(screen.getByDisplayValue('ramesh@example.com')).toBeInTheDocument();
    expect(screen.getByDisplayValue('+919876543210')).toBeInTheDocument();

    // Verify Orchard & Password Cards
    expect(screen.getByRole('heading', { name: /Pomegranate Orchard Specifications|डाळिंब बाग व शेती तपशील/i })).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: /Account Security & Password|खाते सुरक्षा आणि पासवर्ड/i })).toBeInTheDocument();

    // Verify Activity Stats
    await waitFor(() => {
      expect(screen.getByText('2')).toBeInTheDocument(); // 2 scans
      expect(screen.getAllByText('1').length).toBeGreaterThanOrEqual(2); // 1 request and 1 order
    });
  });

  it('allows updating personal info and triggers authApi.updateMe', async () => {
    const updatedUser = {
      ...mockUser,
      fullName: 'Ramesh Patil (Senior)',
      phoneNumber: '+919999888877',
    };
    vi.mocked(authApi.updateMe).mockResolvedValueOnce(updatedUser);

    renderProfile();

    const nameInput = await screen.findByDisplayValue('Ramesh Patil');
    const phoneInput = screen.getByDisplayValue('+919876543210');

    fireEvent.change(nameInput, { target: { value: 'Ramesh Patil (Senior)' } });
    fireEvent.change(phoneInput, { target: { value: '+919999888877' } });

    const saveBtn = screen.getByRole('button', { name: /save-personal-info/i });
    fireEvent.click(saveBtn);

    await waitFor(() => {
      expect(authApi.updateMe).toHaveBeenCalledWith({
        fullName: 'Ramesh Patil (Senior)',
        phoneNumber: '+919999888877',
        preferredLanguage: 'en',
      });
    });

    expect(await screen.findByText(/Profile updated successfully|प्रोफाइल यशस्वीरित्या अद्ययावत केली/i)).toBeInTheDocument();
  });

  it('validates password mismatch before calling changePassword', async () => {
    renderProfile();

    const currInput = await screen.findByLabelText(/Current Password|सध्याचा पासवर्ड/i);
    const newInput = screen.getByLabelText(/^New Password|^नवीन पासवर्ड/i);
    const confirmInput = screen.getByLabelText(/Confirm New Password|नवीन पासवर्डची पुष्टी करा/i);

    fireEvent.change(currInput, { target: { value: 'Pomegranate@2026' } });
    fireEvent.change(newInput, { target: { value: 'NewPassword123!' } });
    fireEvent.change(confirmInput, { target: { value: 'MismatchPassword!' } });

    const changePwdBtn = screen.getByRole('button', { name: /Update Password|पासवर्ड बदला/i });
    fireEvent.click(changePwdBtn);

    expect(authApi.changePassword).not.toHaveBeenCalled();
    expect(await screen.findByText(/New passwords do not match|नवीन पासवर्ड जुळत नाहीत/i)).toBeInTheDocument();
  });

  it('submits valid matching passwords to authApi.changePassword', async () => {
    vi.mocked(authApi.changePassword).mockResolvedValueOnce({
      message: 'Password changed successfully',
      success: true,
    });

    renderProfile();

    const currInput = await screen.findByLabelText(/Current Password|सध्याचा पासवर्ड/i);
    const newInput = screen.getByLabelText(/^New Password|^नवीन पासवर्ड/i);
    const confirmInput = screen.getByLabelText(/Confirm New Password|नवीन पासवर्डची पुष्टी करा/i);

    fireEvent.change(currInput, { target: { value: 'Pomegranate@2026' } });
    fireEvent.change(newInput, { target: { value: 'NewValidPassword123!' } });
    fireEvent.change(confirmInput, { target: { value: 'NewValidPassword123!' } });

    const changePwdBtn = screen.getByRole('button', { name: /Update Password|पासवर्ड बदला/i });
    fireEvent.click(changePwdBtn);

    await waitFor(() => {
      expect(authApi.changePassword).toHaveBeenCalledWith({
        currentPassword: 'Pomegranate@2026',
        newPassword: 'NewValidPassword123!',
      });
    });

    expect(await screen.findByText(/Password updated successfully|पासवर्ड यशस्वीरित्या बदलला/i)).toBeInTheDocument();
  });

  it('persists orchard specifications to local storage', async () => {
    renderProfile();

    const locationInput = await screen.findByLabelText(/Farm Location|बागेचे ठिकाण/i);
    fireEvent.change(locationInput, { target: { value: 'Pandharpur, Solapur' } });

    const saveFarmBtn = screen.getByRole('button', { name: /save-farm-details/i });
    fireEvent.click(saveFarmBtn);

    await waitFor(() => {
      expect(localStorage.getItem('pomeshield_farm_1')).toContain('Pandharpur, Solapur');
    });

    expect(await screen.findByText(/Farm specifications saved|शेती तपशील प्रोफाइलमध्ये जतन झाले/i)).toBeInTheDocument();
  });
});
