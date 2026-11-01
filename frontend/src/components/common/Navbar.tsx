import React from 'react';
import { AppHeader } from '../layout/AppHeader';

/**
 * Navbar component for backward-compatibility with tests and legacy callers.
 * Delegates rendering directly to the unified, shared AppHeader.
 */
export const Navbar: React.FC = () => {
  return <AppHeader />;
};
