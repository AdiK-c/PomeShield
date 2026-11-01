import { apiClient } from './api';
import {
  NotificationItem,
  NotificationPreferences,
  PagedNotificationsResponse,
  PushSubscriptionPayload,
} from '../types';

export const notificationService = {
  /**
   * Fetch user notifications with optional filters and pagination
   */
  async getNotifications(params?: {
    unreadOnly?: boolean;
    category?: string;
    page?: number;
    size?: number;
  }): Promise<NotificationItem[] | PagedNotificationsResponse> {
    const response = await apiClient.get('/notifications', { params });
    return response.data;
  },

  /**
   * Fetch recent notifications list for dropdown
   */
  async getRecentNotifications(limit = 10): Promise<NotificationItem[]> {
    const response = await apiClient.get<NotificationItem[]>('/notifications', {
      params: { unreadOnly: false },
    });
    const list = Array.isArray(response.data) ? response.data : [];
    return list.slice(0, limit);
  },

  /**
   * Fetch current unread notification count
   */
  async getUnreadCount(): Promise<number> {
    const response = await apiClient.get<{ unreadCount: number }>('/notifications/unread-count');
    return response.data?.unreadCount ?? 0;
  },

  /**
   * Mark a single notification as read
   */
  async markAsRead(notificationId: number): Promise<NotificationItem> {
    const response = await apiClient.patch<NotificationItem>(`/notifications/${notificationId}/read`);
    return response.data;
  },

  /**
   * Mark all user notifications as read
   */
  async markAllAsRead(): Promise<{ message: string }> {
    const response = await apiClient.patch<{ message: string }>('/notifications/read-all');
    return response.data;
  },

  /**
   * Fetch user notification preferences
   */
  async getPreferences(): Promise<NotificationPreferences> {
    const response = await apiClient.get<NotificationPreferences>('/notifications/preferences');
    return response.data;
  },

  /**
   * Update user notification preferences
   */
  async updatePreferences(preferences: Partial<NotificationPreferences>): Promise<NotificationPreferences> {
    const response = await apiClient.put<NotificationPreferences>('/notifications/preferences', preferences);
    return response.data;
  },

  /**
   * Register a Web Push subscription
   */
  async subscribePush(payload: PushSubscriptionPayload): Promise<{ message: string }> {
    const response = await apiClient.post<{ message: string }>('/notifications/push-subscription', payload);
    return response.data;
  },

  /**
   * Remove a Web Push subscription
   */
  async unsubscribePush(endpoint: string): Promise<{ message: string }> {
    const response = await apiClient.delete<{ message: string }>('/notifications/push-subscription', {
      params: { endpoint },
    });
    return response.data;
  },
};
