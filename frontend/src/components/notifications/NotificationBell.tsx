import React, { useState, useEffect, useRef, useCallback } from 'react';
import { Bell } from 'lucide-react';
import { notificationService } from '../../services/notificationService';
import { NotificationItem } from '../../types';
import { NotificationDropdown } from './NotificationDropdown';

interface NotificationBellProps {
  variant?: 'light' | 'dark';
}

export const NotificationBell: React.FC<NotificationBellProps> = ({ variant = 'light' }) => {
  const [isOpen, setIsOpen] = useState(false);
  const [unreadCount, setUnreadCount] = useState<number>(0);
  const [recentNotifications, setRecentNotifications] = useState<NotificationItem[]>([]);
  const [loading, setLoading] = useState(false);
  const containerRef = useRef<HTMLDivElement>(null);

  const isDark = variant === 'dark';

  const fetchUnreadCount = useCallback(async () => {
    try {
      const count = await notificationService.getUnreadCount();
      setUnreadCount(count);
    } catch {
      // Graceful fallback on network glitch
    }
  }, []);

  const fetchDropdownData = useCallback(async () => {
    setLoading(true);
    try {
      const [list, count] = await Promise.all([
        notificationService.getRecentNotifications(8),
        notificationService.getUnreadCount(),
      ]);
      setRecentNotifications(list);
      setUnreadCount(count);
    } catch {
      // Graceful fallback
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchUnreadCount();
    const interval = setInterval(fetchUnreadCount, 30000); // 30-sec polling
    return () => clearInterval(interval);
  }, [fetchUnreadCount]);

  const handleToggle = () => {
    if (!isOpen) {
      fetchDropdownData();
    }
    setIsOpen((prev) => !prev);
  };

  const handleMarkAsRead = async (id: number) => {
    try {
      await notificationService.markAsRead(id);
      setRecentNotifications((prev) =>
        prev.map((item) => (item.id === id ? { ...item, isRead: true } : item))
      );
      setUnreadCount((prev) => Math.max(0, prev - 1));
    } catch {
      // Graceful error handling
    }
  };

  const handleMarkAllAsRead = async () => {
    try {
      await notificationService.markAllAsRead();
      setRecentNotifications((prev) => prev.map((item) => ({ ...item, isRead: true })));
      setUnreadCount(0);
    } catch {
      // Graceful error handling
    }
  };

  // Close when clicking outside
  useEffect(() => {
    const handleClickOutside = (event: MouseEvent) => {
      if (containerRef.current && !containerRef.current.contains(event.target as Node)) {
        setIsOpen(false);
      }
    };
    if (isOpen) {
      document.addEventListener('mousedown', handleClickOutside);
    }
    return () => {
      document.removeEventListener('mousedown', handleClickOutside);
    };
  }, [isOpen]);

  return (
    <div className="relative inline-block" ref={containerRef}>
      <button
        type="button"
        onClick={handleToggle}
        aria-expanded={isOpen}
        aria-haspopup="dialog"
        aria-label="Toggle notifications menu"
        className={`relative p-2 rounded-lg transition-all flex items-center justify-center focus:outline-none focus:ring-2 focus:ring-emerald-700/30 ${
          isDark ? 'text-cream hover:text-leaf hover:bg-white/10' : 'hover:bg-black/5'
        }`}
        style={{
          width: '38px',
          height: '38px',
          color: isDark ? '#FAF8F2' : '#1A3323',
          background: isDark ? 'transparent' : 'var(--color-surface, #F4F1E7)',
          border: isDark ? 'none' : '1px solid rgba(37, 53, 42, 0.16)',
          borderRadius: '8px',
        }}
      >
        <Bell size={19} />
        {unreadCount > 0 && (
          <span
            className="absolute top-1.5 right-1.5 flex h-4 min-w-4 px-1 items-center justify-center rounded-full bg-amber-500 text-[10px] font-bold text-slate-950 shadow-md ring-2 ring-forest animate-pulse"
            style={{
              lineHeight: 1,
              backgroundColor: '#E7A94B',
              color: '#102B20',
            }}
          >
            {unreadCount > 99 ? '99+' : unreadCount}
          </span>
        )}
      </button>

      {isOpen && (
        <NotificationDropdown
          notifications={recentNotifications}
          unreadCount={unreadCount}
          loading={loading}
          onMarkAsRead={handleMarkAsRead}
          onMarkAllAsRead={handleMarkAllAsRead}
          onClose={() => setIsOpen(false)}
        />
      )}
    </div>
  );
};
