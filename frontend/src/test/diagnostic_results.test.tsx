import React from 'react';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { MemoryRouter, Routes, Route } from 'react-router-dom';
import { LanguageProvider } from '../context/LanguageContext';
import { AuthProvider } from '../context/AuthContext';
import { ScanResultsPage } from '../pages/ScanResultsPage';
import { scanApi, advisoryApi } from '../services/api';

vi.mock('../services/api', () => ({
  scanApi: {
    getScanById: vi.fn(),
    fetchScanImageBlob: vi.fn().mockResolvedValue('blob:mock-image'),
    getScanExplanation: vi.fn(),
    downloadReport: vi.fn().mockResolvedValue(undefined),
  },
  advisoryApi: {
    getAdvisory: vi.fn().mockResolvedValue({
      diseaseId: 'bacterial_blight',
      language: 'en',
      commonName: 'Bacterial Blight (Telya)',
      causalOrganism: 'Xanthomonas axonopodis pv. punicae',
      symptoms: 'Water soaked oily lesions on rind.',
      preventiveMeasures: 'Bordeaux mixture 1% spray.',
      culturalPractices: 'Sanitation and pruning.',
      monitoringGuidance: 'Weekly orchard scouting.',
      source: {
        title: 'ICAR-NRCP Disease Management Guide',
        organization: 'ICAR-NRCP Solapur',
      },
    }),
  },
  apiClient: {
    interceptors: {
      request: { use: vi.fn() },
      response: { use: vi.fn() },
    },
  },
}));

describe('ScanResultsPage Diagnostic Evaluation Tests', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('renders dual classifier breakdown separating probability from decision margin', async () => {
    vi.mocked(scanApi.getScanById).mockResolvedValueOnce({
      scanId: 42,
      status: 'PROCESSED',
      organType: 'FRUIT',
      scannedAt: '2026-10-28T00:00:00Z',
      predictions: {
        xgboostClass: 'bacterial_blight',
        xgboostConfidence: 0.942,
        ridgeClass: 'bacterial_blight',
        ridgeConfidence: 1.84,
        finalDiagnosis: 'bacterial_blight',
        decisionStatus: 'PREDICTION_ACCEPTED',
        reviewRequired: false,
        modelsAgreed: true,
      },
      severity: {
        status: 'SEVERITY_UNAVAILABLE',
        affectedPercentage: null,
      },
    });

    render(
      <MemoryRouter initialEntries={['/scans/42']}>
        <LanguageProvider>
          <AuthProvider>
            <Routes>
              <Route path="/scans/:id" element={<ScanResultsPage />} />
            </Routes>
          </AuthProvider>
        </LanguageProvider>
      </MemoryRouter>
    );

    // Wait for data load
    await waitFor(() => {
      expect(screen.getByRole('heading', { level: 1, name: /Bacterial Blight/i })).toBeInTheDocument();
      // XGBoost probability formatted
      expect(screen.getAllByText('94.2%').length).toBeGreaterThan(0);
      // Ridge linear decision margin (clearly designated not a probability)
      expect(screen.getByText('1.84')).toBeInTheDocument();
      expect(screen.getByText(/linear margin, not a probability|रेषीय/i)).toBeInTheDocument();
      // Severity unavailable disclosure
      expect(screen.getByText(/Severity Measurement Unavailable|तीव्रता मापन सध्यातरी अनुपलब्ध/i)).toBeInTheDocument();
    });
  });

  it('renders alert when review is required due to classifier disagreement', async () => {
    vi.mocked(scanApi.getScanById).mockResolvedValueOnce({
      scanId: 43,
      status: 'PROCESSED',
      organType: 'FRUIT',
      scannedAt: '2026-10-28T00:00:00Z',
      predictions: {
        xgboostClass: 'anthracnose',
        xgboostConfidence: 0.61,
        ridgeClass: 'cercospora',
        ridgeConfidence: 0.22,
        finalDiagnosis: 'anthracnose',
        decisionStatus: 'REVIEW_REQUIRED',
        reviewRequired: true,
        uncertaintyReason: 'Models disagreed on predicted class',
        modelsAgreed: false,
      },
      severity: {
        status: 'SEVERITY_UNAVAILABLE',
        affectedPercentage: null,
      },
    });

    render(
      <MemoryRouter initialEntries={['/scans/43']}>
        <LanguageProvider>
          <AuthProvider>
            <Routes>
              <Route path="/scans/:id" element={<ScanResultsPage />} />
            </Routes>
          </AuthProvider>
        </LanguageProvider>
      </MemoryRouter>
    );

    await waitFor(() => {
      expect(screen.getAllByText(/Expert Review (Required|Recommended)|पुनरावलोकन/i).length).toBeGreaterThan(0);
      expect(screen.getByText(/Models disagreed on predicted class/i)).toBeInTheDocument();
    });
  });

  it('triggers PDF download when download report buttons are clicked', async () => {
    vi.mocked(scanApi.getScanById).mockResolvedValueOnce({
      scanId: 44,
      status: 'PROCESSED',
      organType: 'FRUIT',
      scannedAt: '2026-10-28T00:00:00Z',
      predictions: {
        finalDiagnosis: 'healthy',
        decisionStatus: 'PREDICTION_ACCEPTED',
      },
      severity: {
        status: 'SEVERITY_UNAVAILABLE',
      },
    });

    render(
      <MemoryRouter initialEntries={['/scans/44']}>
        <LanguageProvider>
          <AuthProvider>
            <Routes>
              <Route path="/scans/:id" element={<ScanResultsPage />} />
            </Routes>
          </AuthProvider>
        </LanguageProvider>
      </MemoryRouter>
    );

    await waitFor(() => {
      expect(screen.getByRole('heading', { level: 1, name: /Healthy/i })).toBeInTheDocument();
    });

    const enBtn = screen.getByRole('button', { name: /Download Report \(English\)/i });
    fireEvent.click(enBtn);
    expect(scanApi.downloadReport).toHaveBeenCalledWith(44, 'en');

    await waitFor(() => {
      expect(screen.getByRole('button', { name: /Download Report \(English\)/i })).toBeInTheDocument();
    });

    const mrBtn = screen.getByRole('button', { name: /आरोग्य पत्रिका \(मराठी PDF\)/i });
    fireEvent.click(mrBtn);
    expect(scanApi.downloadReport).toHaveBeenCalledWith(44, 'mr');
  });
});
