import React from 'react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { LanguageProvider } from '../context/LanguageContext';
import { AuthProvider } from '../context/AuthContext';
import { NotificationBell } from '../components/notifications/NotificationBell';
import { NotificationHistoryPage } from '../pages/NotificationHistoryPage';
import { notificationService } from '../services/notificationService';
import { NotificationItem, NotificationPreferences } from '../types';

vi.mock('../services/notificationService', () => ({
  notificationService: {
    getNotifications: vi.fn(),
    getRecentNotifications: vi.fn(),
    getUnreadCount: vi.fn(),
    markAsRead: vi.fn(),
    markAllAsRead: vi.fn(),
    getPreferences: vi.fn(),
    updatePreferences: vi.fn(),
    subscribePush: vi.fn(),
    unsubscribePush: vi.fn(),
  },
}));

const mockNotifications: NotificationItem[] = [
  {
    id: 1,
    userId: 10,
    recipientRole: 'ROLE_FARMER',
    eventType: 'SCAN_COMPLETED',
    title: 'Scan Result: Healthy Crop',
    message: 'Scan #101 diagnosed as healthy.',
    category: 'SCAN_RESULT',
    deepLink: '/history',
    relatedEntityType: 'SCAN',
    relatedEntityId: 101,
    isRead: false,
    createdAt: new Date().toISOString(),
    readAt: null,
  },
  {
    id: 2,
    userId: 10,
    recipientRole: 'ROLE_FARMER',
    eventType: 'OUTBREAK',
    title: 'Disease Alert: Bacterial Blight',
    message: 'High risk detected in nearby orchard.',
    category: 'DISEASE_ALERT',
    deepLink: '/history',
    relatedEntityType: 'SCAN',
    relatedEntityId: 102,
    isRead: true,
    createdAt: new Date(Date.now() - 3600000).toISOString(),
    readAt: new Date().toISOString(),
  },
];

const mockPreferences: NotificationPreferences = {
  inAppEnabled: true,
  emailEnabled: true,
  smsEnabled: false,
  pushEnabled: false,
  scanAlertsEnabled: true,
  treatmentAlertsEnabled: true,
  orderAlertsEnabled: true,
  paymentAlertsEnabled: true,
  systemAlertsEnabled: true,
};

describe('Notification System Frontend Tests', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.mocked(notificationService.getUnreadCount).mockResolvedValue(1);
    vi.mocked(notificationService.getRecentNotifications).mockResolvedValue(mockNotifications);
    vi.mocked(notificationService.getNotifications).mockResolvedValue(mockNotifications);
    vi.mocked(notificationService.getPreferences).mockResolvedValue(mockPreferences);
    vi.mocked(notificationService.updatePreferences).mockResolvedValue({
      ...mockPreferences,
      smsEnabled: true,
    });
    vi.mocked(notificationService.markAsRead).mockResolvedValue({
      ...mockNotifications[0],
      isRead: true,
    });
    vi.mocked(notificationService.markAllAsRead).mockResolvedValue({
      message: 'All notifications marked as read',
    });
  });

  const renderWithProviders = (ui: React.ReactElement) => {
    return render(
      <MemoryRouter>
        <LanguageProvider>
          <AuthProvider>{ui}</AuthProvider>
        </LanguageProvider>
      </MemoryRouter>
    );
  };

  it('NotificationBell renders and displays live unread count', async () => {
    renderWithProviders(<NotificationBell />);

    await waitFor(() => {
      expect(screen.getByText('1')).toBeInTheDocument();
    });

    const bellBtn = screen.getByRole('button', { name: /toggle notifications/i });
    expect(bellBtn).toBeInTheDocument();

    // Toggle dropdown
    fireEvent.click(bellBtn);

    await waitFor(() => {
      expect(screen.getByText('Scan Result: Healthy Crop')).toBeInTheDocument();
      expect(screen.getByText('Disease Alert: Bacterial Blight')).toBeInTheDocument();
    });
  });

  it('NotificationBell marks single notification as read', async () => {
    renderWithProviders(<NotificationBell />);

    const bellBtn = screen.getByRole('button', { name: /toggle notifications/i });
    fireEvent.click(bellBtn);

    await waitFor(() => {
      expect(screen.getByText('Scan Result: Healthy Crop')).toBeInTheDocument();
    });

    const markReadBtn = screen.getByTitle(/mark as read/i);
    fireEvent.click(markReadBtn);

    await waitFor(() => {
      expect(notificationService.markAsRead).toHaveBeenCalledWith(1);
    });
  });

  it('NotificationHistoryPage renders categories and notifications', async () => {
    renderWithProviders(<NotificationHistoryPage />);

    await waitFor(() => {
      expect(screen.getByText('Notifications')).toBeInTheDocument();
      expect(screen.getByText('Scan Result: Healthy Crop')).toBeInTheDocument();
      expect(screen.getByText('Disease Alert: Bacterial Blight')).toBeInTheDocument();
    });

    // Check category filter pills
    expect(screen.getByText('All Categories')).toBeInTheDocument();
    expect(screen.getByText('Disease Alerts')).toBeInTheDocument();
  });

  it('NotificationHistoryPage toggles and saves preferences', async () => {
    renderWithProviders(<NotificationHistoryPage />);

    await waitFor(() => {
      expect(screen.getByText('Notifications')).toBeInTheDocument();
    });

    // Open preferences drawer
    const prefsBtn = screen.getByRole('button', { name: /notification preferences/i });
    fireEvent.click(prefsBtn);

    await waitFor(() => {
      expect(screen.getByText('Delivery Channels')).toBeInTheDocument();
      expect(screen.getByText('In-App Alerts')).toBeInTheDocument();
      expect(screen.getByText('Email Notifications')).toBeInTheDocument();
      expect(screen.getByText('SMS Alerts')).toBeInTheDocument();
    });

    // Submit preferences
    const saveBtn = screen.getByRole('button', { name: /save changes/i });
    fireEvent.click(saveBtn);

    await waitFor(() => {
      expect(notificationService.updatePreferences).toHaveBeenCalled();
    });
  });
});
