import React from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Bell,
  CheckCheck,
  AlertTriangle,
  Activity,
  HeartPulse,
  Package,
  CreditCard,
  ShieldAlert,
  Award,
  Store,
  User,
  ExternalLink,
  Check,
} from 'lucide-react';
import { NotificationItem } from '../../types';
import { useLanguage } from '../../context/LanguageContext';

interface NotificationDropdownProps {
  notifications: NotificationItem[];
  unreadCount: number;
  loading: boolean;
  onMarkAsRead: (id: number) => void;
  onMarkAllAsRead: () => void;
  onClose: () => void;
}

export const NotificationDropdown: React.FC<NotificationDropdownProps> = ({
  notifications,
  unreadCount,
  loading,
  onMarkAsRead,
  onMarkAllAsRead,
  onClose,
}) => {
  const navigate = useNavigate();
  const { t } = useLanguage();

  const getCategoryIcon = (category: string) => {
    switch (category?.toUpperCase()) {
      case 'SCAN_RESULT':
        return <Activity size={16} className="text-emerald-400" />;
      case 'DISEASE_ALERT':
        return <AlertTriangle size={16} className="text-amber-400" />;
      case 'TREATMENT':
        return <HeartPulse size={16} className="text-blue-400" />;
      case 'EXPERT_REVIEW':
        return <Award size={16} className="text-purple-400" />;
      case 'ORDER':
        return <Package size={16} className="text-indigo-400" />;
      case 'PAYMENT':
        return <CreditCard size={16} className="text-emerald-400" />;
      case 'SECURITY':
        return <ShieldAlert size={16} className="text-rose-400" />;
      case 'ACCOUNT':
        return <User size={16} className="text-sky-400" />;
      case 'MARKETPLACE':
        return <Store size={16} className="text-teal-400" />;
      case 'SYSTEM':
      default:
        return <Bell size={16} className="text-zinc-400" />;
    }
  };

  const handleNotificationClick = (item: NotificationItem) => {
    if (!item.isRead) {
      onMarkAsRead(item.id);
    }
    onClose();
    if (item.deepLink) {
      navigate(item.deepLink);
    }
  };

  const formatTimestamp = (isoDate: string) => {
    try {
      const date = new Date(isoDate);
      const now = new Date();
      const diffMs = now.getTime() - date.getTime();
      const diffMins = Math.floor(diffMs / 60000);
      const diffHours = Math.floor(diffMins / 60);
      const diffDays = Math.floor(diffHours / 24);

      if (diffMins < 1) return 'Just now';
      if (diffMins < 60) return `${diffMins}m ago`;
      if (diffHours < 24) return `${diffHours}h ago`;
      if (diffDays < 7) return `${diffDays}d ago`;
      return date.toLocaleDateString();
    } catch {
      return '';
    }
  };

  return (
    <div
      className="notification-dropdown shadow-2xl rounded-xl border border-white/10 bg-zinc-950/95 backdrop-blur-xl text-zinc-100"
      style={{
        position: 'absolute',
        top: 'calc(100% + 8px)',
        right: 0,
        width: '380px',
        maxWidth: '90vw',
        zIndex: 1100,
        overflow: 'hidden',
      }}
      role="dialog"
      aria-label="Notifications"
    >
      {/* Header */}
      <div className="flex items-center justify-between px-4 py-3 border-b border-white/10 bg-white/[0.02]">
        <div className="flex items-center gap-2">
          <span className="font-semibold text-sm tracking-wide text-zinc-100">
            {t('notificationsTitle')}
          </span>
          {unreadCount > 0 && (
            <span className="px-1.5 py-0.5 text-xs font-bold rounded-full bg-emerald-500/20 text-emerald-400 border border-emerald-500/30">
              {unreadCount}
            </span>
          )}
        </div>
        {unreadCount > 0 && (
          <button
            type="button"
            onClick={onMarkAllAsRead}
            className="flex items-center gap-1 text-xs text-emerald-400 hover:text-emerald-300 font-medium transition-colors"
          >
            <CheckCheck size={14} />
            <span>{t('markAllAsRead')}</span>
          </button>
        )}
      </div>

      {/* Body List */}
      <div className="max-h-[380px] overflow-y-auto divide-y divide-white/5">
        {loading ? (
          <div className="p-8 text-center text-zinc-400 text-xs">Loading notifications...</div>
        ) : notifications.length === 0 ? (
          <div className="p-8 text-center flex flex-col items-center justify-center gap-2">
            <Bell size={28} className="text-zinc-600 mb-1" />
            <p className="text-zinc-400 text-xs font-medium">{t('noNotifications')}</p>
          </div>
        ) : (
          notifications.map((item) => (
            <div
              key={item.id}
              onClick={() => handleNotificationClick(item)}
              className={`p-3.5 transition-colors cursor-pointer flex gap-3 items-start hover:bg-white/[0.04] ${
                !item.isRead ? 'bg-emerald-500/[0.04]' : ''
              }`}
            >
              <div className="p-2 rounded-lg bg-white/5 border border-white/10 shrink-0 mt-0.5">
                {getCategoryIcon(item.category)}
              </div>
              <div className="flex-1 min-w-0">
                <div className="flex items-start justify-between gap-2">
                  <h4 className={`text-xs truncate ${!item.isRead ? 'font-semibold text-zinc-100' : 'font-medium text-zinc-300'}`}>
                    {item.title}
                  </h4>
                  <span className="text-[10px] text-zinc-500 shrink-0 mt-0.5">
                    {formatTimestamp(item.createdAt)}
                  </span>
                </div>
                <p className="text-xs text-zinc-400 line-clamp-2 mt-1 leading-relaxed">
                  {item.message}
                </p>
                <div className="flex items-center justify-between mt-2 pt-1 border-t border-white/[0.04]">
                  <span className="text-[10px] font-mono tracking-wider uppercase px-1.5 py-0.5 rounded bg-white/5 text-zinc-400 border border-white/5">
                    {item.category}
                  </span>
                  {!item.isRead && (
                    <button
                      type="button"
                      onClick={(e) => {
                        e.stopPropagation();
                        onMarkAsRead(item.id);
                      }}
                      className="text-[11px] text-zinc-400 hover:text-emerald-400 flex items-center gap-1 transition-colors"
                      title={t('markRead')}
                    >
                      <Check size={12} />
                      <span>{t('markRead')}</span>
                    </button>
                  )}
                </div>
              </div>
            </div>
          ))
        )}
      </div>

      {/* Footer */}
      <div className="p-2.5 border-t border-white/10 bg-white/[0.02] flex items-center justify-center">
        <button
          type="button"
          onClick={() => {
            onClose();
            navigate('/notifications');
          }}
          className="w-full py-1.5 px-3 rounded-lg text-xs font-medium text-center text-zinc-300 hover:text-emerald-400 hover:bg-white/5 flex items-center justify-center gap-1.5 transition-colors"
        >
          <span>{t('viewAllNotifications')}</span>
          <ExternalLink size={13} />
        </button>
      </div>
    </div>
  );
};
