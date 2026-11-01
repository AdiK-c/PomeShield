import React from 'react';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { BrowserRouter } from 'react-router-dom';
import { LanguageProvider } from '../context/LanguageContext';
import { AuthProvider } from '../context/AuthContext';
import { NewScanPage } from '../pages/NewScanPage';
import { scanApi } from '../services/api';

vi.mock('../services/api', () => ({
  scanApi: {
    uploadScan: vi.fn(),
  },
  apiClient: {
    interceptors: {
      request: { use: vi.fn() },
      response: { use: vi.fn() },
    },
  },
}));

// Mock URL.createObjectURL / revokeObjectURL for JSDOM
globalThis.URL.createObjectURL = vi.fn(() => 'blob:mock-image-url');
globalThis.URL.revokeObjectURL = vi.fn();

const renderComponent = () => {
  return render(
    <BrowserRouter>
      <LanguageProvider>
        <AuthProvider>
          <NewScanPage />
        </AuthProvider>
      </LanguageProvider>
    </BrowserRouter>
  );
};

describe('NewScanPage Upload Validation Tests', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('rejects unsupported file formats with error banner', async () => {
    renderComponent();

    const file = new File(['dummy-content'], 'document.pdf', { type: 'application/pdf' });
    const input = document.querySelector('input[type="file"]') as HTMLInputElement;

    fireEvent.change(input, { target: { files: [file] } });

    await waitFor(() => {
      expect(screen.getByText(/Unsupported format|असमर्थित फॉरमॅट/i)).toBeInTheDocument();
      expect(scanApi.uploadScan).not.toHaveBeenCalled();
    });
  });

  it('rejects image files exceeding 10 MB size limit', async () => {
    renderComponent();

    // 11 MB dummy file
    const oversizedBytes = new Uint8Array(11 * 1024 * 1024);
    const file = new File([oversizedBytes], 'huge.jpg', { type: 'image/jpeg' });
    const input = document.querySelector('input[type="file"]') as HTMLInputElement;

    fireEvent.change(input, { target: { files: [file] } });

    await waitFor(() => {
      expect(screen.getByText(/Image exceeds maximum 10 MB|कमाल १० MB/i)).toBeInTheDocument();
      expect(scanApi.uploadScan).not.toHaveBeenCalled();
    });
  });

  it('accepts valid JPEG image and activates submit button', async () => {
    renderComponent();

    const file = new File(['valid-image-bytes'], 'leaf_blight.jpg', { type: 'image/jpeg' });
    const input = document.querySelector('input[type="file"]') as HTMLInputElement;

    fireEvent.change(input, { target: { files: [file] } });

    await waitFor(() => {
      expect(screen.getByAltText(/Scan Preview/i)).toBeInTheDocument();
      const submitBtn = screen.getByRole('button', { name: /Analyze Image|रोग निदान/i });
      expect(submitBtn).not.toBeDisabled();
    });
  });
});
