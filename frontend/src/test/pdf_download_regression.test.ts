import { describe, it, expect, vi, beforeEach } from 'vitest';
import { scanApi, apiClient } from '../services/api';

describe('PDF Download Error Handling & Binary Validation', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('rejects invalid or non-numeric scanId immediately', async () => {
    await expect(scanApi.downloadReport(0, 'en')).rejects.toMatchObject({
      status: 400,
      error: 'Bad Request',
    });

    await expect(scanApi.downloadReport(NaN, 'en')).rejects.toMatchObject({
      status: 400,
      error: 'Bad Request',
    });
  });

  it('rejects empty document response', async () => {
    vi.spyOn(apiClient, 'get').mockResolvedValueOnce({
      data: new Blob([], { type: 'application/pdf' }),
      status: 200,
      headers: {},
    });

    await expect(scanApi.downloadReport(10, 'en')).rejects.toMatchObject({
      status: 500,
      error: 'Empty Document',
    });
  });

  it('detects JSON error response payload returned in Blob format', async () => {
    const errorJson = JSON.stringify({
      status: 404,
      message: 'Scan record not found with id: 999',
      error: 'Not Found',
    });
    const errorBlob = new Blob([errorJson], { type: 'application/json' });

    vi.spyOn(apiClient, 'get').mockResolvedValueOnce({
      data: errorBlob,
      status: 404,
      headers: { 'content-type': 'application/json' },
    });

    await expect(scanApi.downloadReport(999, 'en')).rejects.toMatchObject({
      status: 404,
      message: 'Scan record not found with id: 999',
      error: 'Not Found',
    });
  });

  it('triggers browser anchor click for valid PDF blob response', async () => {
    const pdfData = new Uint8Array([0x25, 0x50, 0x44, 0x46, 0x2d, 0x31, 0x2e, 0x34]); // %PDF-1.4
    const validBlob = new Blob([pdfData], { type: 'application/pdf' });

    vi.spyOn(apiClient, 'get').mockResolvedValueOnce({
      data: validBlob,
      status: 200,
      headers: { 'content-type': 'application/pdf' },
    });

    const createObjectURLSpy = vi.spyOn(window.URL, 'createObjectURL').mockReturnValue('blob:mock-url');
    const revokeObjectURLSpy = vi.spyOn(window.URL, 'revokeObjectURL').mockImplementation(() => {});

    await scanApi.downloadReport(5, 'mr');

    expect(createObjectURLSpy).toHaveBeenCalled();
  });
});
