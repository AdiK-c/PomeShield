import React from 'react';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { BrowserRouter } from 'react-router-dom';
import { LanguageProvider } from '../context/LanguageContext';
import { AuthProvider } from '../context/AuthContext';
import { ScanHistoryPage } from '../pages/ScanHistoryPage';
import { scanApi } from '../services/api';

vi.mock('../services/api', () => ({
  scanApi: {
    getScans: vi.fn(),
    deleteScan: vi.fn(),
    downloadReport: vi.fn(),
  },
  apiClient: {
    interceptors: {
      request: { use: vi.fn() },
      response: { use: vi.fn() },
    },
  },
}));

describe('ScanHistoryPage Tests', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('renders scan history records and allows filtering by disease', async () => {
    vi.mocked(scanApi.getScans).mockResolvedValueOnce([
      {
        scanId: 1,
        status: 'PROCESSED',
        organType: 'FRUIT',
        scannedAt: '2026-10-28T00:00:00Z',
        predictions: {
          finalDiagnosis: 'bacterial_blight',
          xgboostConfidence: 0.95,
          ridgeConfidence: 1.8,
          decisionStatus: 'PREDICTION_ACCEPTED',
        },
      },
      {
        scanId: 2,
        status: 'PROCESSED',
        organType: 'LEAF',
        scannedAt: '2026-10-27T00:00:00Z',
        predictions: {
          finalDiagnosis: 'healthy',
          xgboostConfidence: 0.88,
          ridgeConfidence: 1.2,
          decisionStatus: 'PREDICTION_ACCEPTED',
        },
      },
    ]);

    render(
      <BrowserRouter>
        <LanguageProvider>
          <AuthProvider>
            <ScanHistoryPage />
          </AuthProvider>
        </LanguageProvider>
      </BrowserRouter>
    );

    await waitFor(() => {
      expect(screen.getByText('#1')).toBeInTheDocument();
      expect(screen.getByText('#2')).toBeInTheDocument();
    });

    // Test filter select (first select is disease class filter)
    const selects = screen.getAllByRole('combobox');
    fireEvent.change(selects[0], { target: { value: 'bacterial_blight' } });

    await waitFor(() => {
      expect(screen.getByText('#1')).toBeInTheDocument();
      expect(screen.queryByText('#2')).not.toBeInTheDocument();
    });
  });

  it('renders empty state when no scans are returned', async () => {
    vi.mocked(scanApi.getScans).mockResolvedValueOnce([]);

    render(
      <BrowserRouter>
        <LanguageProvider>
          <AuthProvider>
            <ScanHistoryPage />
          </AuthProvider>
        </LanguageProvider>
      </BrowserRouter>
    );

    await waitFor(() => {
      expect(screen.getByText(/No Scans Found|कोणतेही स्कॅन आढळले नाहीत/i)).toBeInTheDocument();
      expect(screen.getAllByRole('link', { name: /New Scan|New Disease Scan|नवीन/i }).length).toBeGreaterThan(0);
    });
  });
});
