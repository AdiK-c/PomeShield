-- =============================================================================
-- V7: Complete Notification System Expansion
-- Target RDBMS: PostgreSQL 15+ / Compatible with H2 in PostgreSQL Mode
-- =============================================================================

-- 1. Add category and deep_link columns to marketplace_notifications
ALTER TABLE marketplace_notifications
    ADD COLUMN IF NOT EXISTS category VARCHAR(50) DEFAULT 'MARKETPLACE' NOT NULL;

ALTER TABLE marketplace_notifications
    ADD COLUMN IF NOT EXISTS deep_link VARCHAR(500);

CREATE INDEX IF NOT EXISTS idx_notifications_user_cat ON marketplace_notifications (user_id, category, created_at DESC);

-- 2. Notification Preferences Table
CREATE TABLE IF NOT EXISTS notification_preferences (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    in_app_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    email_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    sms_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    push_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    scan_alerts_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    treatment_alerts_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    order_alerts_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    payment_alerts_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    system_alerts_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_notif_pref_user ON notification_preferences(user_id);

-- 3. Browser Push Subscriptions Table
CREATE TABLE IF NOT EXISTS push_subscriptions (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    endpoint TEXT NOT NULL,
    p256dh_key TEXT NOT NULL,
    auth_key TEXT NOT NULL,
    user_agent VARCHAR(255),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT uq_push_sub_user_endpoint UNIQUE (user_id, endpoint)
);

CREATE INDEX IF NOT EXISTS idx_push_sub_user ON push_subscriptions(user_id);
