import axios, { AxiosError } from 'axios';
import {
  AuthResponse,
  UserProfile,
  ScanResponse,
  ReviewCase,
  UpdateReviewPayload,
  AdvisoryDetails,
  Capabilities,
  ExplainResponse,
  ApiError,
} from '../types';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api/v1';

export const apiClient = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Accept': 'application/json',
  },
  timeout: 30000,
});

// Request Interceptor: Attach JWT Bearer Token
apiClient.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('pome_auth_token');
    if (token && config.headers) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => Promise.reject(error)
);

// Response Interceptor: Format error & handle 401 without reload loop
apiClient.interceptors.response.use(
  (response) => response,
  (error: AxiosError<ApiError>) => {
    if (error.response?.status === 401) {
      // Clear token only if we're not already on login/register
      if (typeof window !== 'undefined' && !window.location.pathname.includes('/login') && !window.location.pathname.includes('/register')) {
        localStorage.removeItem('pome_auth_token');
        localStorage.removeItem('pome_auth_user');
        window.dispatchEvent(new CustomEvent('auth:expired'));
      }
    }
    return Promise.reject(parseApiError(error));
  }
);

export function parseApiError(error: AxiosError<ApiError>): ApiError {
  if (error.response && error.response.data) {
    const data = error.response.data;

    // Handle case where error response was received as a Blob (e.g. from responseType: 'blob')
    if (data instanceof Blob) {
      return {
        status: error.response.status,
        message:
          error.response.status === 401
            ? 'Authentication session expired or unauthorized. Please log in.'
            : error.response.status === 403
            ? 'Access denied: You do not have permission to view or download this report.'
            : error.response.status === 404
            ? 'Requested resource not found.'
            : 'Download failed: Server error during document generation.',
        error: error.response.statusText || 'Download Error',
      };
    }

    return {
      status: error.response.status,
      message: data.message || error.message || 'An unexpected error occurred',
      error: data.error || 'Server Error',
      details: data.details,
      path: data.path,
      requestId: data.requestId,
    };
  }
  if (error.request) {
    return {
      status: 503,
      message: 'Cannot reach backend server. Please check if the Spring Boot service is running.',
      error: 'Network Error',
    };
  }
  return {
    status: 500,
    message: error.message || 'Client request failure',
    error: 'Client Error',
  };
}

// 1. Authentication APIs
export const authApi = {
  login: async (credentials: { username?: string; usernameOrEmail?: string; password: string }): Promise<AuthResponse> => {
    const payload = {
      usernameOrEmail: (credentials.usernameOrEmail || credentials.username || '').trim(),
      password: credentials.password,
    };
    const res = await apiClient.post<AuthResponse>('/auth/login', payload);
    return res.data;
  },

  register: async (payload: {
    username: string;
    email: string;
    password: string;
    fullName: string;
    phoneNumber?: string;
    preferredLanguage?: string;
  }): Promise<AuthResponse> => {
    const res = await apiClient.post<AuthResponse>('/auth/register', payload);
    return res.data;
  },

  getMe: async (): Promise<UserProfile> => {
    const res = await apiClient.get<UserProfile>('/auth/me');
    return res.data;
  },

  updateMe: async (payload: {
    fullName?: string;
    phoneNumber?: string;
    preferredLanguage?: string;
  }): Promise<UserProfile> => {
    const res = await apiClient.put<UserProfile>('/auth/me', payload);
    return res.data;
  },

  changePassword: async (payload: {
    currentPassword?: string;
    oldPassword?: string;
    newPassword?: string;
  }): Promise<{ message: string; success: boolean }> => {
    const res = await apiClient.post<{ message: string; success: boolean }>('/auth/change-password', payload);
    return res.data;
  },
};

// 2. Scan & Diagnosis APIs
export const scanApi = {
  uploadScan: async (formData: FormData, lang: 'en' | 'mr' = 'en'): Promise<ScanResponse> => {
    const res = await apiClient.post<ScanResponse>(`/scans?lang=${lang}`, formData, {
      headers: {
        'Content-Type': 'multipart/form-data',
      },
    });
    return res.data;
  },

  getScans: async (all: boolean = true, page: number = 0, size: number = 20): Promise<ScanResponse[]> => {
    const res = await apiClient.get<ScanResponse[]>(`/scans?all=${all}&page=${page}&size=${size}`);
    return res.data;
  },

  getScanById: async (scanId: number): Promise<ScanResponse> => {
    const res = await apiClient.get<ScanResponse>(`/scans/${scanId}`);
    return res.data;
  },

  deleteScan: async (scanId: number): Promise<void> => {
    await apiClient.delete(`/scans/${scanId}`);
  },

  getScanImageUrl: (scanId: number): string => {
    return `${API_BASE_URL}/scans/${scanId}/image`;
  },

  fetchScanImageBlob: async (scanId: number): Promise<string> => {
    const res = await apiClient.get(`/scans/${scanId}/image`, {
      responseType: 'blob',
      headers: {
        'Accept': 'image/*, application/octet-stream',
      },
    });
    return URL.createObjectURL(res.data);
  },

  getScanExplanation: async (scanId: number, targetClass?: string): Promise<ExplainResponse> => {
    const res = await apiClient.get<ExplainResponse>(`/scans/${scanId}/explain`, {
      params: targetClass ? { target_class: targetClass } : undefined,
    });
    return res.data;
  },

  downloadReport: async (scanId: number, lang: 'en' | 'mr' = 'en'): Promise<void> => {
    if (!scanId || isNaN(Number(scanId))) {
      throw {
        status: 400,
        message: 'Invalid scan identifier provided for download.',
        error: 'Bad Request',
      } as ApiError;
    }

    const res = await apiClient.get(`/scans/${scanId}/report?lang=${lang}`, {
      responseType: 'blob',
      headers: {
        'Accept': 'application/pdf, application/json',
      },
    });

    // Validate response data
    const data = res.data;
    if (!data || !(data instanceof Blob) || data.size === 0) {
      throw {
        status: 500,
        message: 'Received empty response from server while generating PDF.',
        error: 'Empty Document',
      } as ApiError;
    }

    // Verify MIME type or inspect binary header
    if (data.type && !data.type.includes('pdf') && !data.type.includes('octet-stream')) {
      // If server returned JSON inside the blob
      try {
        const text = await data.text();
        const json = JSON.parse(text);
        throw {
          status: res.status || 500,
          message: json.message || 'Server returned an error instead of PDF data.',
          error: json.error || 'Download Error',
        } as ApiError;
      } catch (e: any) {
        if (e && e.status) throw e;
        throw {
          status: 500,
          message: 'Received non-PDF data from server.',
          error: 'Invalid Format',
        } as ApiError;
      }
    }

    // Wrap in application/pdf Blob
    const pdfBlob = new Blob([data], { type: 'application/pdf' });
    const url = window.URL.createObjectURL(pdfBlob);
    try {
      const link = document.createElement('a');
      link.href = url;
      link.setAttribute('download', `pomegranate_health_bulletin_${scanId}_${lang}.pdf`);
      link.style.display = 'none';
      document.body.appendChild(link);
      link.click();
      document.body.removeChild(link);
    } finally {
      // Allow the browser event loop to initiate download before releasing URL
      setTimeout(() => {
        window.URL.revokeObjectURL(url);
      }, 1000);
    }
  },
};

// 3. Agronomist Review APIs
export const reviewApi = {
  getReviews: async (status?: string): Promise<ReviewCase[]> => {
    const params = status ? { status } : undefined;
    const res = await apiClient.get<ReviewCase[]>('/reviews', { params });
    return res.data;
  },

  getReviewById: async (reviewId: number): Promise<ReviewCase> => {
    const res = await apiClient.get<ReviewCase>(`/reviews/${reviewId}`);
    return res.data;
  },

  updateReview: async (reviewId: number, payload: UpdateReviewPayload): Promise<ReviewCase> => {
    const res = await apiClient.patch<ReviewCase>(`/reviews/${reviewId}`, payload);
    return res.data;
  },
};

// 4. Advisory Knowledge Base APIs
export const advisoryApi = {
  getCatalog: async (): Promise<Record<string, unknown>> => {
    const res = await apiClient.get<Record<string, unknown>>('/advisory');
    return res.data;
  },

  getAdvisory: async (diseaseClass: string, lang: 'en' | 'mr' = 'en'): Promise<AdvisoryDetails> => {
    const res = await apiClient.get<AdvisoryDetails>(`/advisory/${diseaseClass}?lang=${lang}`);
    return res.data;
  },
};

// 5. System Health & Capabilities
export const systemApi = {
  getCapabilities: async (): Promise<Capabilities> => {
    const res = await apiClient.get<Capabilities>('/capabilities');
    return res.data;
  },

  getHealth: async (): Promise<{ status: string; ai_status: string }> => {
    const res = await apiClient.get('/health');
    return res.data;
  },
};
