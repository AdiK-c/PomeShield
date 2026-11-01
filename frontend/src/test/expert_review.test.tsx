import React from 'react';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { MemoryRouter, Routes, Route } from 'react-router-dom';
import { LanguageProvider } from '../context/LanguageContext';
import { AuthProvider } from '../context/AuthContext';
import { ExpertReviewQueuePage } from '../pages/ExpertReviewQueuePage';
import { ExpertReviewDetailPage } from '../pages/ExpertReviewDetailPage';
import { reviewApi, scanApi } from '../services/api';

vi.mock('../services/api', () => ({
  reviewApi: {
    getReviews: vi.fn(),
    getReviewById: vi.fn(),
    updateReview: vi.fn(),
  },
  scanApi: {
    getScanById: vi.fn(),
    fetchScanImageBlob: vi.fn().mockResolvedValue('blob:mock-image'),
  },
  apiClient: {
    interceptors: {
      request: { use: vi.fn() },
      response: { use: vi.fn() },
    },
  },
}));

describe('Expert Review Workflow Tests', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('renders expert review queue with flagged cases', async () => {
    vi.mocked(reviewApi.getReviews).mockResolvedValueOnce([
      {
        reviewId: 101,
        scanId: 5,
        originalPredictedClass: 'anthracnose',
        verifiedDiseaseClass: undefined,
        reviewStatus: 'PENDING',
        uncertaintyReason: 'Classifiers disagreed',
        modelsAgreed: false,
      },
    ]);

    render(
      <MemoryRouter initialEntries={['/expert/reviews']}>
        <LanguageProvider>
          <AuthProvider>
            <ExpertReviewQueuePage />
          </AuthProvider>
        </LanguageProvider>
      </MemoryRouter>
    );

    await waitFor(() => {
      expect(screen.getByText('#101')).toBeInTheDocument();
      expect(screen.getByText('Scan #5')).toBeInTheDocument();
      expect(screen.getByText('Classifiers disagreed')).toBeInTheDocument();
      expect(screen.getByRole('link', { name: /Inspect & Verify/i })).toBeInTheDocument();
    });
  });

  it('submits agronomist review determination and displays success banner', async () => {
    vi.mocked(reviewApi.getReviewById).mockResolvedValueOnce({
      reviewId: 102,
      scanId: 8,
      originalPredictedClass: 'bacterial_blight',
      verifiedDiseaseClass: 'bacterial_blight',
      reviewStatus: 'PENDING',
      uncertaintyReason: 'Entropy threshold exceeded',
      modelsAgreed: true,
    });

    vi.mocked(scanApi.getScanById).mockResolvedValueOnce({
      scanId: 8,
      status: 'PROCESSED',
      organType: 'FRUIT',
      scannedAt: '2026-10-28T00:00:00Z',
    });

    vi.mocked(reviewApi.updateReview).mockResolvedValueOnce({
      reviewId: 102,
      scanId: 8,
      expertName: 'expert_patil',
      verifiedDiseaseClass: 'bacterial_blight',
      reviewStatus: 'APPROVED',
      expertComments: 'Confirmed characteristic oily lesion morphology.',
      reviewedAt: new Date().toISOString(),
    });

    render(
      <MemoryRouter initialEntries={['/expert/reviews/102']}>
        <LanguageProvider>
          <AuthProvider>
            <Routes>
              <Route path="/expert/reviews/:id" element={<ExpertReviewDetailPage />} />
            </Routes>
          </AuthProvider>
        </LanguageProvider>
      </MemoryRouter>
    );

    await waitFor(() => {
      expect(screen.getByText(/Expert Triage: Review #102/i)).toBeInTheDocument();
    });

    const submitBtn = screen.getByRole('button', { name: /Commit Expert Verification/i });
    fireEvent.click(submitBtn);

    await waitFor(() => {
      expect(reviewApi.updateReview).toHaveBeenCalledWith(102, {
        reviewStatus: 'APPROVED',
        verifiedDiseaseClass: 'bacterial_blight',
        expertComments: undefined,
      });
      expect(screen.getByText(/successfully verified and saved|यशस्वीरीत्या/i)).toBeInTheDocument();
    });
  });
});
