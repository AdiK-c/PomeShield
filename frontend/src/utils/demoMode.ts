/**
 * PomeShield Demo Mode & Environment Isolation Guard
 *
 * Ensures that demo authentication, role overrides, seeded dashboard data,
 * and preview fixtures can NEVER be accessed or activated in production.
 *
 * Production blocking is UNCONDITIONAL:
 * If import.meta.env.PROD is true, getActiveDemoRole() always returns null.
 * No environment variable or configuration can override this in production.
 * Demo fixtures are strictly restricted to development and test environments.
 */

export const getActiveDemoRole = (): 'farmer' | 'seller' | 'expert' | 'admin' | null => {
  // UNCONDITIONAL production blocking: Never allow demo roles in production
  if (import.meta.env.PROD) {
    return null;
  }

  // Only allow in development or test environments
  if (!import.meta.env.DEV) {
    return null;
  }

  try {
    if (typeof window === 'undefined') {
      return null;
    }
    const params = new URLSearchParams(window.location.search);
    const demo = params.get('demoRole');
    if (demo === 'farmer' || demo === 'seller' || demo === 'expert' || demo === 'admin') {
      return demo;
    }
    return null;
  } catch {
    return null;
  }
};

export const isDemoModeActive = (): boolean => {
  return getActiveDemoRole() !== null;
};
