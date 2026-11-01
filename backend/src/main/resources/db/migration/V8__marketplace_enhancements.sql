-- =============================================================================
-- V8: Marketplace Enhancements (Order tracking, cancellation reasons, and product descriptors)
-- Target RDBMS: PostgreSQL 15+ / Compatible with H2 in PostgreSQL Mode
-- =============================================================================

-- 1. Add tracking_number and cancellation_reason to orders
ALTER TABLE orders
    ADD COLUMN IF NOT EXISTS tracking_number VARCHAR(100);

ALTER TABLE orders
    ADD COLUMN IF NOT EXISTS cancellation_reason VARCHAR(500);

CREATE INDEX IF NOT EXISTS idx_orders_fulfillment_status ON orders (fulfillment_status);

-- 2. Add description, image_url, and is_featured to products
ALTER TABLE products
    ADD COLUMN IF NOT EXISTS description TEXT;

ALTER TABLE products
    ADD COLUMN IF NOT EXISTS image_url VARCHAR(500);

ALTER TABLE products
    ADD COLUMN IF NOT EXISTS is_featured BOOLEAN DEFAULT FALSE NOT NULL;
