import React, { createContext, useContext, useState, useEffect } from 'react';
import { UserProfile, UserRole } from '../types';
import { authApi } from '../services/api';
import { getActiveDemoRole } from '../utils/demoMode';

interface AuthContextType {
  user: UserProfile | null;
  token: string | null;
  isAuthenticated: boolean;
  isLoading: boolean;
  isFarmer: boolean;
  isExpert: boolean;
  isAdmin: boolean;
  login: (username: string, password: string) => Promise<void>;
  register: (payload: {
    username: string;
    email: string;
    password: string;
    fullName: string;
    phoneNumber?: string;
    preferredLanguage?: string;
  }) => Promise<void>;
  updateProfile: (payload: {
    fullName?: string;
    phoneNumber?: string;
    preferredLanguage?: string;
  }) => Promise<UserProfile>;
  refreshProfile: () => Promise<UserProfile>;
  logout: () => void;
}

export const AuthContext = createContext<AuthContextType | undefined>(undefined);

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [user, setUser] = useState<UserProfile | null>(() => {
    const demo = getActiveDemoRole();
    if (demo === 'farmer') {
      return { id: 1, username: 'farmer_ramesh', fullName: 'Ramesh Patil', role: 'ROLE_FARMER', email: 'ramesh@example.com', createdAt: '2026-10-01' };
    }
    if (demo === 'seller') {
      return { id: 3, username: 'seller_krishi', fullName: 'Kisan Krishi Seva Kendra', role: 'ROLE_SELLER', email: 'kisan@dealer.com', createdAt: '2026-10-01' };
    }
    if (demo === 'expert') {
      return { id: 2, username: 'expert_sharma', fullName: 'Dr. V. K. Sharma', role: 'ROLE_EXPERT', email: 'sharma@nrcp.org', createdAt: '2026-10-01' };
    }
    if (demo === 'admin') {
      return { id: 4, username: 'admin_system', fullName: 'System Administrator', role: 'ROLE_ADMIN', email: 'admin@pomeshield.com', createdAt: '2026-10-01' };
    }
    const cached = localStorage.getItem('pome_auth_user');
    if (cached) {
      try {
        return JSON.parse(cached);
      } catch {
        return null;
      }
    }
    return null;
  });

  const [token, setToken] = useState<string | null>(() => {
    if (getActiveDemoRole()) return 'demo-preview-token';
    return localStorage.getItem('pome_auth_token');
  });

  const [isLoading, setIsLoading] = useState<boolean>(() => {
    if (getActiveDemoRole()) return false;
    const storedToken = localStorage.getItem('pome_auth_token');
    return !!storedToken;
  });

  // Validate token on mount
  useEffect(() => {
    const initAuth = async () => {
      if (getActiveDemoRole()) {
        setIsLoading(false);
        return;
      }
      const storedToken = localStorage.getItem('pome_auth_token');
      if (storedToken) {
        try {
          const profile = await authApi.getMe();
          setUser(profile);
          localStorage.setItem('pome_auth_user', JSON.stringify(profile));
        } catch {
          // Token invalid or expired
          logout();
        }
      }
      setIsLoading(false);
    };

    initAuth();

    // Listen to expiration events dispatched by API interceptor
    const handleExpired = () => {
      logout();
    };
    window.addEventListener('auth:expired', handleExpired);
    return () => window.removeEventListener('auth:expired', handleExpired);
  }, []);

  const login = async (username: string, password: string) => {
    setIsLoading(true);
    try {
      const authRes = await authApi.login({ username, password });
      setToken(authRes.token);
      setUser(authRes.user);
      localStorage.setItem('pome_auth_token', authRes.token);
      localStorage.setItem('pome_auth_user', JSON.stringify(authRes.user));
    } finally {
      setIsLoading(false);
    }
  };

  const register = async (payload: {
    username: string;
    email: string;
    password: string;
    fullName: string;
    phoneNumber?: string;
    preferredLanguage?: string;
  }) => {
    setIsLoading(true);
    try {
      const authRes = await authApi.register(payload);
      setToken(authRes.token);
      setUser(authRes.user);
      localStorage.setItem('pome_auth_token', authRes.token);
      localStorage.setItem('pome_auth_user', JSON.stringify(authRes.user));
    } finally {
      setIsLoading(false);
    }
  };

  const updateProfile = async (payload: {
    fullName?: string;
    phoneNumber?: string;
    preferredLanguage?: string;
  }): Promise<UserProfile> => {
    const updated = await authApi.updateMe(payload);
    setUser(updated);
    localStorage.setItem('pome_auth_user', JSON.stringify(updated));
    return updated;
  };

  const refreshProfile = async (): Promise<UserProfile> => {
    const profile = await authApi.getMe();
    setUser(profile);
    localStorage.setItem('pome_auth_user', JSON.stringify(profile));
    return profile;
  };

  const logout = () => {
    setToken(null);
    setUser(null);
    localStorage.removeItem('pome_auth_token');
    localStorage.removeItem('pome_auth_user');
  };

  const role: UserRole | undefined = user?.role;
  const isFarmer = role === 'ROLE_FARMER';
  const isExpert = role === 'ROLE_EXPERT' || role === 'ROLE_ADMIN';
  const isAdmin = role === 'ROLE_ADMIN';

  return (
    <AuthContext.Provider
      value={{
        user,
        token,
        isAuthenticated: !!token && !!user,
        isLoading,
        isFarmer,
        isExpert,
        isAdmin,
        login,
        register,
        updateProfile,
        refreshProfile,
        logout,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
};

export const useAuth = (): AuthContextType => {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
};
