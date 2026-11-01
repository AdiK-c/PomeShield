import React, { useState, useEffect, useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Bell,
  CheckCheck,
  Check,
  Filter,
  Settings,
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
  Save,
  Sliders,
  X,
  Mail,
  Smartphone,
  Globe,
  Radio,
} from 'lucide-react';
import { notificationService } from '../services/notificationService';
import { NotificationItem, NotificationPreferences } from '../types';
import { useLanguage } from '../context/LanguageContext';

const CATEGORIES = [
  { key: 'ALL', labelKey: 'allCategories', defaultLabel: 'All Categories' },
  { key: 'SYSTEM', labelKey: 'systemCat', defaultLabel: 'System' },
  { key: 'SCAN_RESULT', labelKey: 'scanResults', defaultLabel: 'Scan Results' },
  { key: 'DISEASE_ALERT', labelKey: 'diseaseAlerts', defaultLabel: 'Disease Alerts' },
  { key: 'TREATMENT', labelKey: 'treatmentsCat', defaultLabel: 'Treatments' },
  { key: 'EXPERT_REVIEW', labelKey: 'expertReviews', defaultLabel: 'Expert Reviews' },
  { key: 'MARKETPLACE', labelKey: 'marketplaceCat', defaultLabel: 'Marketplace' },
  { key: 'ORDER', labelKey: 'ordersCat', defaultLabel: 'Orders' },
  { key: 'PAYMENT', labelKey: 'paymentsCat', defaultLabel: 'Payments' },
  { key: 'ACCOUNT', labelKey: 'accountCat', defaultLabel: 'Account' },
  { key: 'SECURITY', labelKey: 'securityCat', defaultLabel: 'Security' },
];

export const NotificationHistoryPage: React.FC = () => {
  const navigate = useNavigate();
  const { t } = useLanguage();

  const [notifications, setNotifications] = useState<NotificationItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [selectedCategory, setSelectedCategory] = useState<string>('ALL');
  const [unreadOnly, setUnreadOnly] = useState<boolean>(false);
  const [unreadCount, setUnreadCount] = useState<number>(0);

  // Preferences Drawer State
  const [showPreferences, setShowPreferences] = useState<boolean>(false);
  const [preferences, setPreferences] = useState<NotificationPreferences>({
    inAppEnabled: true,
    emailEnabled: true,
    smsEnabled: false,
    pushEnabled: false,
    scanAlertsEnabled: true,
    treatmentAlertsEnabled: true,
    orderAlertsEnabled: true,
    paymentAlertsEnabled: true,
    systemAlertsEnabled: true,
  });
  const [savingPrefs, setSavingPrefs] = useState(false);
  const [prefSuccess, setPrefSuccess] = useState<string | null>(null);

  const loadNotifications = useCallback(async () => {
    setLoading(true);
    try {
      const [data, count] = await Promise.all([
        notificationService.getNotifications({
          unreadOnly,
          category: selectedCategory === 'ALL' ? undefined : selectedCategory,
        }),
        notificationService.getUnreadCount(),
      ]);

      const items = Array.isArray(data) ? data : (data as any)?.content || [];
      setNotifications(items);
      setUnreadCount(count);
    } catch {
      // Graceful fallback
    } finally {
      setLoading(false);
    }
  }, [selectedCategory, unreadOnly]);

  const loadPreferences = useCallback(async () => {
    try {
      const prefs = await notificationService.getPreferences();
      setPreferences(prefs);
    } catch {
      // Fallback
    }
  }, []);

  useEffect(() => {
    loadNotifications();
  }, [loadNotifications]);

  useEffect(() => {
    loadPreferences();
  }, [loadPreferences]);

  const handleMarkAsRead = async (id: number) => {
    try {
      await notificationService.markAsRead(id);
      setNotifications((prev) =>
        prev.map((n) => (n.id === id ? { ...n, isRead: true } : n))
      );
      setUnreadCount((prev) => Math.max(0, prev - 1));
    } catch {
      // Graceful error handling
    }
  };

  const handleMarkAllAsRead = async () => {
    try {
      await notificationService.markAllAsRead();
      setNotifications((prev) => prev.map((n) => ({ ...n, isRead: true })));
      setUnreadCount(0);
    } catch {
      // Graceful error handling
    }
  };

  const handleSavePreferences = async (e: React.FormEvent) => {
    e.preventDefault();
    setSavingPrefs(true);
    setPrefSuccess(null);
    try {
      const updated = await notificationService.updatePreferences(preferences);
      setPreferences(updated);
      setPrefSuccess(t('preferencesSaved'));
      setTimeout(() => setPrefSuccess(null), 4000);
    } catch {
      // Error handling
    } finally {
      setSavingPrefs(false);
    }
  };

  const getCategoryIcon = (category: string) => {
    switch (category?.toUpperCase()) {
      case 'SCAN_RESULT':
        return <Activity size={18} className="text-emerald-400" />;
      case 'DISEASE_ALERT':
        return <AlertTriangle size={18} className="text-amber-400" />;
      case 'TREATMENT':
        return <HeartPulse size={18} className="text-blue-400" />;
      case 'EXPERT_REVIEW':
        return <Award size={18} className="text-purple-400" />;
      case 'ORDER':
        return <Package size={18} className="text-indigo-400" />;
      case 'PAYMENT':
        return <CreditCard size={18} className="text-emerald-400" />;
      case 'SECURITY':
        return <ShieldAlert size={18} className="text-rose-400" />;
      case 'ACCOUNT':
        return <User size={18} className="text-sky-400" />;
      case 'MARKETPLACE':
        return <Store size={18} className="text-teal-400" />;
      case 'SYSTEM':
      default:
        return <Bell size={18} className="text-zinc-400" />;
    }
  };

  return (
    <div className="min-h-screen bg-zinc-950 text-zinc-100 py-10 px-4 sm:px-6 lg:px-8">
      <div className="max-w-5xl mx-auto space-y-8">
        {/* Page Header */}
        <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 pb-6 border-b border-white/10">
          <div>
            <div className="flex items-center gap-3">
              <div className="p-2.5 rounded-xl bg-emerald-500/10 border border-emerald-500/20 text-emerald-400">
                <Bell size={24} />
              </div>
              <h1 className="text-2xl sm:text-3xl font-bold tracking-tight text-white">
                {t('notificationsTitle')}
              </h1>
              {unreadCount > 0 && (
                <span className="px-2.5 py-0.5 text-xs font-semibold rounded-full bg-emerald-500/20 text-emerald-400 border border-emerald-500/30">
                  {unreadCount} unread
                </span>
              )}
            </div>
            <p className="mt-2 text-sm text-zinc-400">
              {t('notificationsSubtitle')}
            </p>
          </div>

          <div className="flex items-center gap-3">
            {unreadCount > 0 && (
              <button
                type="button"
                onClick={handleMarkAllAsRead}
                className="btn btn-secondary text-xs flex items-center gap-2 py-2 px-3.5"
              >
                <CheckCheck size={16} />
                <span>{t('markAllAsRead')}</span>
              </button>
            )}
            <button
              type="button"
              onClick={() => setShowPreferences((v) => !v)}
              className="btn btn-outline-emerald text-xs flex items-center gap-2 py-2 px-3.5"
            >
              <Settings size={16} />
              <span>{t('notificationPreferences')}</span>
            </button>
          </div>
        </div>

        {/* Preferences Panel (Collapsible) */}
        {showPreferences && (
          <form
            onSubmit={handleSavePreferences}
            className="p-6 rounded-2xl bg-zinc-900/90 border border-emerald-500/30 backdrop-blur-md shadow-xl space-y-6 animate-fadeIn"
          >
            <div className="flex items-center justify-between border-b border-white/10 pb-4">
              <div className="flex items-center gap-2">
                <Sliders size={20} className="text-emerald-400" />
                <h2 className="text-lg font-semibold text-white">
                  {t('notificationPreferences')}
                </h2>
              </div>
              <button
                type="button"
                onClick={() => setShowPreferences(false)}
                className="text-zinc-400 hover:text-white p-1 rounded-lg hover:bg-white/5"
              >
                <X size={20} />
              </button>
            </div>

            {prefSuccess && (
              <div className="p-3.5 rounded-xl bg-emerald-500/10 border border-emerald-500/30 text-emerald-400 text-xs font-medium flex items-center gap-2">
                <Check size={16} />
                <span>{prefSuccess}</span>
              </div>
            )}

            <div className="grid grid-cols-1 md:grid-cols-2 gap-8">
              {/* Delivery Channels */}
              <div className="space-y-4">
                <h3 className="text-xs font-bold uppercase tracking-wider text-zinc-400 flex items-center gap-2">
                  <Radio size={14} className="text-emerald-400" />
                  <span>{t('channelPreferences')}</span>
                </h3>

                <div className="space-y-3">
                  <label className="flex items-center justify-between p-3 rounded-xl bg-white/[0.02] border border-white/5 hover:border-white/10 cursor-pointer">
                    <div className="flex items-center gap-3">
                      <Bell size={18} className="text-emerald-400" />
                      <div>
                        <div className="text-xs font-medium text-white">{t('inAppChannel')}</div>
                        <div className="text-[11px] text-zinc-400">In-application notification bell & history</div>
                      </div>
                    </div>
                    <input
                      type="checkbox"
                      checked={preferences.inAppEnabled}
                      onChange={(e) =>
                        setPreferences({ ...preferences, inAppEnabled: e.target.checked })
                      }
                      className="w-4 h-4 accent-emerald-500 rounded cursor-pointer"
                    />
                  </label>

                  <label className="flex items-center justify-between p-3 rounded-xl bg-white/[0.02] border border-white/5 hover:border-white/10 cursor-pointer">
                    <div className="flex items-center gap-3">
                      <Mail size={18} className="text-blue-400" />
                      <div>
                        <div className="text-xs font-medium text-white">{t('emailChannel')}</div>
                        <div className="text-[11px] text-zinc-400">Digest emails to registered address</div>
                      </div>
                    </div>
                    <input
                      type="checkbox"
                      checked={preferences.emailEnabled}
                      onChange={(e) =>
                        setPreferences({ ...preferences, emailEnabled: e.target.checked })
                      }
                      className="w-4 h-4 accent-emerald-500 rounded cursor-pointer"
                    />
                  </label>

                  <label className="flex items-center justify-between p-3 rounded-xl bg-white/[0.02] border border-white/5 hover:border-white/10 cursor-pointer">
                    <div className="flex items-center gap-3">
                      <Smartphone size={18} className="text-purple-400" />
                      <div>
                        <div className="text-xs font-medium text-white">{t('smsChannel')}</div>
                        <div className="text-[11px] text-zinc-400">Direct urgent SMS to verified mobile number</div>
                      </div>
                    </div>
                    <input
                      type="checkbox"
                      checked={preferences.smsEnabled}
                      onChange={(e) =>
                        setPreferences({ ...preferences, smsEnabled: e.target.checked })
                      }
                      className="w-4 h-4 accent-emerald-500 rounded cursor-pointer"
                    />
                  </label>

                  <label className="flex items-center justify-between p-3 rounded-xl bg-white/[0.02] border border-white/5 hover:border-white/10 cursor-pointer">
                    <div className="flex items-center gap-3">
                      <Globe size={18} className="text-amber-400" />
                      <div>
                        <div className="text-xs font-medium text-white">{t('pushChannel')}</div>
                        <div className="text-[11px] text-zinc-400">Browser background Web Push notifications</div>
                      </div>
                    </div>
                    <input
                      type="checkbox"
                      checked={preferences.pushEnabled}
                      onChange={(e) =>
                        setPreferences({ ...preferences, pushEnabled: e.target.checked })
                      }
                      className="w-4 h-4 accent-emerald-500 rounded cursor-pointer"
                    />
                  </label>
                </div>
              </div>

              {/* Alert Types */}
              <div className="space-y-4">
                <h3 className="text-xs font-bold uppercase tracking-wider text-zinc-400 flex items-center gap-2">
                  <Filter size={14} className="text-emerald-400" />
                  <span>{t('categoryPreferences')}</span>
                </h3>

                <div className="space-y-3">
                  <label className="flex items-center justify-between p-3 rounded-xl bg-white/[0.02] border border-white/5 hover:border-white/10 cursor-pointer">
                    <div className="text-xs font-medium text-white">{t('scanAlertsPref')}</div>
                    <input
                      type="checkbox"
                      checked={preferences.scanAlertsEnabled}
                      onChange={(e) =>
                        setPreferences({ ...preferences, scanAlertsEnabled: e.target.checked })
                      }
                      className="w-4 h-4 accent-emerald-500 rounded cursor-pointer"
                    />
                  </label>

                  <label className="flex items-center justify-between p-3 rounded-xl bg-white/[0.02] border border-white/5 hover:border-white/10 cursor-pointer">
                    <div className="text-xs font-medium text-white">{t('treatmentAlertsPref')}</div>
                    <input
                      type="checkbox"
                      checked={preferences.treatmentAlertsEnabled}
                      onChange={(e) =>
                        setPreferences({ ...preferences, treatmentAlertsEnabled: e.target.checked })
                      }
                      className="w-4 h-4 accent-emerald-500 rounded cursor-pointer"
                    />
                  </label>

                  <label className="flex items-center justify-between p-3 rounded-xl bg-white/[0.02] border border-white/5 hover:border-white/10 cursor-pointer">
                    <div className="text-xs font-medium text-white">{t('orderAlertsPref')}</div>
                    <input
                      type="checkbox"
                      checked={preferences.orderAlertsEnabled}
                      onChange={(e) =>
                        setPreferences({ ...preferences, orderAlertsEnabled: e.target.checked })
                      }
                      className="w-4 h-4 accent-emerald-500 rounded cursor-pointer"
                    />
                  </label>

                  <label className="flex items-center justify-between p-3 rounded-xl bg-white/[0.02] border border-white/5 hover:border-white/10 cursor-pointer">
                    <div className="text-xs font-medium text-white">{t('paymentAlertsPref')}</div>
                    <input
                      type="checkbox"
                      checked={preferences.paymentAlertsEnabled}
                      onChange={(e) =>
                        setPreferences({ ...preferences, paymentAlertsEnabled: e.target.checked })
                      }
                      className="w-4 h-4 accent-emerald-500 rounded cursor-pointer"
                    />
                  </label>

                  <label className="flex items-center justify-between p-3 rounded-xl bg-white/[0.02] border border-white/5 hover:border-white/10 cursor-pointer">
                    <div className="text-xs font-medium text-white">{t('systemAlertsPref')}</div>
                    <input
                      type="checkbox"
                      checked={preferences.systemAlertsEnabled}
                      onChange={(e) =>
                        setPreferences({ ...preferences, systemAlertsEnabled: e.target.checked })
                      }
                      className="w-4 h-4 accent-emerald-500 rounded cursor-pointer"
                    />
                  </label>
                </div>
              </div>
            </div>

            <div className="flex justify-end pt-4 border-t border-white/10">
              <button
                type="submit"
                disabled={savingPrefs}
                className="btn btn-primary text-xs flex items-center gap-2 py-2 px-5"
              >
                <Save size={15} />
                <span>{savingPrefs ? t('saving') : t('saveChanges')}</span>
              </button>
            </div>
          </form>
        )}

        {/* Filters and Search Bar */}
        <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
          <div className="flex items-center gap-2 overflow-x-auto pb-2 sm:pb-0 scrollbar-none">
            {CATEGORIES.map((cat) => (
              <button
                key={cat.key}
                type="button"
                onClick={() => setSelectedCategory(cat.key)}
                className={`px-3 py-1.5 rounded-xl text-xs font-medium whitespace-nowrap transition-all border ${
                  selectedCategory === cat.key
                    ? 'bg-emerald-500/20 text-emerald-300 border-emerald-500/40 shadow-sm'
                    : 'bg-white/[0.03] text-zinc-400 border-white/5 hover:border-white/10 hover:text-white'
                }`}
              >
                {t(cat.labelKey) || cat.defaultLabel}
              </button>
            ))}
          </div>

          <label className="flex items-center gap-2 text-xs text-zinc-300 cursor-pointer shrink-0">
            <input
              type="checkbox"
              checked={unreadOnly}
              onChange={(e) => setUnreadOnly(e.target.checked)}
              className="w-4 h-4 accent-emerald-500 rounded cursor-pointer"
            />
            <span>{t('unreadOnly')}</span>
          </label>
        </div>

        {/* Notifications List */}
        <div className="space-y-3">
          {loading ? (
            <div className="p-12 text-center text-zinc-400 text-sm">
              Loading notifications...
            </div>
          ) : notifications.length === 0 ? (
            <div className="p-16 text-center rounded-2xl bg-zinc-900/40 border border-white/5 flex flex-col items-center justify-center gap-3">
              <Bell size={40} className="text-zinc-600 mb-1" />
              <h3 className="text-sm font-semibold text-zinc-300">{t('noNotifications')}</h3>
              <p className="text-xs text-zinc-500 max-w-sm">
                When scans complete, treatments match, or order statuses update, you will receive real-time notifications here.
              </p>
            </div>
          ) : (
            notifications.map((item) => (
              <div
                key={item.id}
                className={`p-4 sm:p-5 rounded-2xl border transition-all flex flex-col sm:flex-row sm:items-center justify-between gap-4 ${
                  !item.isRead
                    ? 'bg-zinc-900/80 border-emerald-500/30 shadow-lg shadow-emerald-500/5'
                    : 'bg-zinc-900/40 border-white/5 hover:border-white/10'
                }`}
              >
                <div className="flex items-start gap-4">
                  <div className="p-3 rounded-xl bg-white/5 border border-white/10 shrink-0 mt-0.5">
                    {getCategoryIcon(item.category)}
                  </div>
                  <div className="space-y-1">
                    <div className="flex items-center gap-2 flex-wrap">
                      <span className="text-[10px] font-mono tracking-wider uppercase px-2 py-0.5 rounded bg-white/5 text-zinc-400 border border-white/5">
                        {item.category}
                      </span>
                      <span className="text-xs text-zinc-500">
                        {new Date(item.createdAt).toLocaleString()}
                      </span>
                      {!item.isRead && (
                        <span className="w-2 h-2 rounded-full bg-emerald-400"></span>
                      )}
                    </div>
                    <h3 className={`text-sm ${!item.isRead ? 'font-semibold text-white' : 'font-medium text-zinc-300'}`}>
                      {item.title}
                    </h3>
                    <p className="text-xs text-zinc-400 leading-relaxed max-w-2xl">
                      {item.message}
                    </p>
                  </div>
                </div>

                <div className="flex items-center gap-2 sm:self-center shrink-0">
                  {item.deepLink && (
                    <button
                      type="button"
                      onClick={() => {
                        if (!item.isRead) handleMarkAsRead(item.id);
                        navigate(item.deepLink!);
                      }}
                      className="btn btn-secondary text-xs flex items-center gap-1.5 py-1.5 px-3"
                    >
                      <span>View</span>
                      <ExternalLink size={13} />
                    </button>
                  )}
                  {!item.isRead && (
                    <button
                      type="button"
                      onClick={() => handleMarkAsRead(item.id)}
                      className="p-1.5 rounded-lg text-zinc-400 hover:text-emerald-400 hover:bg-white/5 transition-colors"
                      title={t('markRead')}
                    >
                      <Check size={16} />
                    </button>
                  )}
                </div>
              </div>
            ))
          )}
        </div>
      </div>
    </div>
  );
};
export default NotificationHistoryPage;
