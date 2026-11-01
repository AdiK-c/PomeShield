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
    getAdvisory: vi.fn(),
  },
  apiClient: {
    interceptors: {
      request: { use: vi.fn() },
      response: { use: vi.fn() },
    },
  },
}));

describe('Severity Measurement and Incomplete Advisory UI Tests', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('renders SEVERITY_UNAVAILABLE state with honest protocol disclosure without fabricating percentages', async () => {
    vi.mocked(scanApi.getScanById).mockResolvedValueOnce({
      scanId: 50,
      status: 'COMPLETED',
      organType: 'FRUIT',
      scannedAt: '2026-10-29T10:00:00Z',
      predictions: {
        finalDiagnosis: 'anthracnose',
        xgboostClass: 'anthracnose',
        xgboostConfidence: 0.88,
        ridgeClass: 'anthracnose',
        ridgeConfidence: 1.45,
        modelsAgreed: true,
      },
      severity: {
        status: 'SEVERITY_UNAVAILABLE',
        assessmentMethod: 'UNAVAILABLE',
        notes: 'Automated pixel-level surface lesion quantification is unavailable on this baseline dataset.',
      },
      reviewId: 105,
    });

    vi.mocked(advisoryApi.getAdvisory).mockResolvedValueOnce({
      diseaseId: 'anthracnose',
      language: 'en',
      commonName: 'Anthracnose / Fruit Rot',
      symptoms: 'Circular sunken dark lesions with concentric salmon-pink spores.',
      preventiveMeasures: 'Prune mummified fruits and spray Difenoconazole before monsoon.',
      culturalPractices: 'Sanitize canopy and destroy fallen infected matter.',
      monitoringGuidance: 'Scout weekly for fruit lesions after rainfall events.',
      whenToConsultExpert: 'Consult local extension office if fruit rot exceeds 5%.',
      source: {
        title: 'ICAR-NRCP Anthracnose Advisory Guidelines',
        organization: 'ICAR - National Research Centre on Pomegranate, Solapur',
        url: 'https://nrcpomegranate.icar.gov.in',
      },
      reviewStatus: 'verified',
    });

    render(
      <MemoryRouter initialEntries={['/scans/50']}>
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
      expect(screen.getByText(/Severity Measurement Unavailable/i)).toBeInTheDocument();
      expect(screen.getByText(/Honest Research Protocol/i)).toBeInTheDocument();
      expect(screen.getByText(/Automated pixel-level surface lesion quantification is unavailable/i)).toBeInTheDocument();
      expect(screen.getByText(/View Expert Review/i)).toBeInTheDocument();
    });
  });

  it('renders MANUAL_EXPERT_ESTIMATE state displaying agronomist grade, estimated percentage, and reviewer without claiming automated segmentation', async () => {
    vi.mocked(scanApi.getScanById).mockResolvedValueOnce({
      scanId: 51,
      status: 'COMPLETED',
      organType: 'FRUIT',
      scannedAt: '2026-10-29T10:00:00Z',
      predictions: {
        finalDiagnosis: 'bacterial_blight',
        xgboostClass: 'bacterial_blight',
        xgboostConfidence: 0.95,
        ridgeClass: 'bacterial_blight',
        ridgeConfidence: 2.1,
        modelsAgreed: true,
      },
      severity: {
        status: 'MANUAL_EXPERT_ESTIMATE',
        severityGrade: 'MODERATE',
        affectedPercentage: 18.5,
        assessmentMethod: 'MANUAL_VISUAL_ESTIMATE',
        reviewerName: 'Dr. Sunita Sharma (Agronomist)',
        affectedRegions: 'Upper Canopy, Fruit Calyx',
        notes: 'MANUAL_EXPERT_ESTIMATE | Reviewer: Dr. Sunita Sharma | Regions: Upper Canopy, Fruit Calyx',
      },
      reviewId: 106,
    });

    vi.mocked(advisoryApi.getAdvisory).mockResolvedValueOnce({
      diseaseId: 'bacterial_blight',
      language: 'en',
      commonName: 'Bacterial Blight / Oily Spot (Telya)',
      symptoms: 'Water-soaked spots with yellow halo.',
      preventiveMeasures: 'Plant certified tissue-cultured saplings.',
      culturalPractices: 'Prune twigs and disinfect tools.',
      monitoringGuidance: 'Weekly inspection of inner canopy.',
      source: {
        title: 'ICAR-NRCP Guidelines',
        organization: 'ICAR - National Research Centre on Pomegranate, Solapur',
        url: 'https://nrcpomegranate.icar.gov.in',
      },
      reviewStatus: 'verified',
    });

    render(
      <MemoryRouter initialEntries={['/scans/51']}>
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
      expect(screen.getByText(/Disease Severity: Manual Agronomist Estimate/i)).toBeInTheDocument();
      expect(screen.getByText(/Agronomist Triage/i)).toBeInTheDocument();
      expect(screen.getByText('MODERATE')).toBeInTheDocument();
      expect(screen.getByText('18.5%')).toBeInTheDocument();
      expect(screen.getByText('Dr. Sunita Sharma (Agronomist)')).toBeInTheDocument();
      expect(screen.getByText(/Upper Canopy, Fruit Calyx/i)).toBeInTheDocument();
      expect(screen.getByText(/No synthetic pixel-level segmentation mask is fabricated/i)).toBeInTheDocument();
    });
  });

  it('suppresses empty headings when optional advisory fields are missing', async () => {
    vi.mocked(scanApi.getScanById).mockResolvedValueOnce({
      scanId: 52,
      status: 'COMPLETED',
      organType: 'LEAF',
      scannedAt: '2026-10-29T10:00:00Z',
      predictions: {
        finalDiagnosis: 'healthy',
        xgboostClass: 'healthy',
        xgboostConfidence: 0.98,
        modelsAgreed: true,
      },
      severity: {
        status: 'SEVERITY_UNAVAILABLE',
      },
    });

    // Advisory where culturalPractices and monitoringGuidance are undefined/empty
    vi.mocked(advisoryApi.getAdvisory).mockResolvedValueOnce({
      diseaseId: 'healthy',
      language: 'en',
      commonName: 'Healthy Pomegranate Tissue',
      symptoms: 'Glossy green foliage with no lesions.',
      preventiveMeasures: 'Maintain balanced micronutrient fertigation.',
      culturalPractices: '',
      monitoringGuidance: '',
      source: {
        title: 'General Health Guidelines',
        organization: 'ICAR-NRCP Solapur',
        url: 'https://nrcpomegranate.icar.gov.in',
      },
      reviewStatus: 'verified',
    });

    render(
      <MemoryRouter initialEntries={['/scans/52']}>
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
      expect(screen.getByText('Symptoms')).toBeInTheDocument();
      expect(screen.getByText('Preventive Measures')).toBeInTheDocument();
      // Cultural & Orchard Practices and Field Monitoring Guidance should NOT be rendered when empty
      expect(screen.queryByText('Cultural & Orchard Practices')).not.toBeInTheDocument();
      expect(screen.queryByText('Field Monitoring Guidance')).not.toBeInTheDocument();
    });
  });

  it('renders Grad-CAM feature attribution legend and disclaims lesion segmentation', async () => {
    vi.mocked(scanApi.getScanById).mockResolvedValueOnce({
      scanId: 53,
      status: 'COMPLETED',
      organType: 'FRUIT',
      scannedAt: '2026-10-29T10:00:00Z',
      predictions: {
        finalDiagnosis: 'cercospora',
        xgboostClass: 'cercospora',
        xgboostConfidence: 0.91,
        modelsAgreed: true,
      },
      severity: { status: 'SEVERITY_UNAVAILABLE' },
    });

    vi.mocked(advisoryApi.getAdvisory).mockResolvedValueOnce({
      diseaseId: 'cercospora',
      language: 'en',
      commonName: 'Cercospora Leaf/Fruit Spot',
      symptoms: 'Circular brown spots with greyish centers.',
      preventiveMeasures: 'Adequate tree spacing and aeration.',
      culturalPractices: 'Rake and destroy fallen leaves.',
      monitoringGuidance: 'Weekly check of lower canopy foliage.',
      source: { title: 'ICAR-NRCP Guide', organization: 'ICAR-NRCP Solapur' },
      reviewStatus: 'verified',
    });

    vi.mocked(scanApi.getScanExplanation).mockResolvedValueOnce({
      request_id: 'req-gradcam-test',
      explanation_method: 'Grad-CAM',
      explanation_status: 'SUCCESS',
      target_class: 'cercospora',
      image_dimensions: [224, 224],
      gradcam_heatmap_shape: [224, 224],
      gradcam_heatmap_base64: 'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==',
      limitations: ['Feature attribution saliency, not microscopic segmentation'],
    });

    render(
      <MemoryRouter initialEntries={['/scans/53']}>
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
      expect(screen.getByRole('button', { name: 'Highlight Key Areas' })).toBeInTheDocument();
      expect(screen.getByRole('button', { name: 'View Heatmap' })).toBeInTheDocument();
    });

    const highlightBtn = screen.getByRole('button', { name: 'Highlight Key Areas' });
    fireEvent.click(highlightBtn);

    await waitFor(() => {
      expect(screen.getByText(/Heatmap Color Legend \(Feature Attribution\):/i)).toBeInTheDocument();
      expect(screen.getByText(/Red \/ Warm: High model focus/i)).toBeInTheDocument();
      expect(screen.getByText(/Blue \/ Cool: Low focus \/ background/i)).toBeInTheDocument();
      expect(screen.getByText(/MobileNetV2 convolutional feature attention \(Grad-CAM\)/i)).toBeInTheDocument();
      expect(screen.getByText(/NOT a pixel-accurate lesion segmentation mask/i)).toBeInTheDocument();
    });
  });

  it('handles explanation request failure gracefully with inline alert and retry button', async () => {
    vi.mocked(scanApi.getScanById).mockResolvedValueOnce({
      scanId: 54,
      status: 'COMPLETED',
      organType: 'FRUIT',
      scannedAt: '2026-10-29T10:00:00Z',
      predictions: {
        finalDiagnosis: 'alternaria',
        xgboostClass: 'alternaria',
        modelsAgreed: true,
      },
      severity: { status: 'SEVERITY_UNAVAILABLE' },
    });

    vi.mocked(advisoryApi.getAdvisory).mockResolvedValueOnce({
      diseaseId: 'alternaria',
      language: 'en',
      commonName: 'Alternaria Fruit Spot',
      symptoms: 'Target-board concentric rings.',
      preventiveMeasures: 'Drainage improvement.',
      culturalPractices: 'Sanitation.',
      monitoringGuidance: 'Daily check.',
      source: { title: 'ICAR-NRCP Guide', organization: 'ICAR-NRCP Solapur' },
      reviewStatus: 'verified',
    });

    vi.mocked(scanApi.getScanExplanation).mockRejectedValueOnce(new Error('503 Service Unavailable'));

    render(
      <MemoryRouter initialEntries={['/scans/54']}>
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
      expect(screen.getByRole('button', { name: 'Highlight Key Areas' })).toBeInTheDocument();
      expect(screen.getByRole('button', { name: 'View Heatmap' })).toBeInTheDocument();
    });

    const highlightBtn = screen.getByRole('button', { name: 'Highlight Key Areas' });
    fireEvent.click(highlightBtn);

    await waitFor(() => {
      expect(screen.getByText(/Visual feature attribution is temporarily unavailable/i)).toBeInTheDocument();
      expect(screen.getByRole('button', { name: /Retry/i })).toBeInTheDocument();
    });
  });

  it('renders dedicated leaf assessment track with Plant Organ: Leaf badge, entomological pest badge, and uncalibrated score notice', async () => {
    vi.mocked(scanApi.getScanById).mockResolvedValueOnce({
      scanId: 60,
      status: 'COMPLETED',
      organType: 'LEAF',
      scannedAt: '2026-10-29T11:00:00Z',
      predictions: {
        finalDiagnosis: 'aphid_infestation',
        xgboostClass: 'aphid_infestation',
        xgboostConfidence: 0.89,
        ridgeClass: 'aphid_infestation',
        ridgeConfidence: 1.62,
        modelsAgreed: true,
        decisionStatus: 'PREDICTION_ACCEPTED',
      },
      severity: {
        status: 'SEVERITY_UNAVAILABLE',
        notes: 'Automated leaf lesion segmentation is unavailable.',
      },
    });

    vi.mocked(advisoryApi.getAdvisory).mockResolvedValueOnce({
      diseaseId: 'aphid_infestation',
      language: 'en',
      commonName: 'Pomegranate Aphid Infestation',
      causalOrganism: 'Aphis punicae Passerini',
      symptoms: 'Clusters of sap-sucking aphids on leaf undersides.',
      preventiveMeasures: 'Install yellow sticky traps.',
      culturalPractices: 'Spray neem oil.',
      monitoringGuidance: 'Check 10 trees weekly.',
      whenToConsultExpert: 'Consult agronomist if >15% shoots infested.',
      source: { title: 'ICAR-NRCP Pest Guide', organization: 'ICAR-NRCP Solapur' },
      reviewStatus: 'verified',
    });

    render(
      <MemoryRouter initialEntries={['/scans/60']}>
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
      expect(screen.getByText(/Plant Organ: Leaf/i)).toBeInTheDocument();
      expect(screen.getByText(/Entomological Pest Infestation/i)).toBeInTheDocument();
      expect(screen.getByText(/Assessed Foliar Condition/i)).toBeInTheDocument();
      expect(screen.getByText(/Model Confidence Score/i)).toBeInTheDocument();
    });
  });
});
