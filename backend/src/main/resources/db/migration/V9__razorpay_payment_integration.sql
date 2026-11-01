-- Phase 5: Complete Razorpay Payment Gateway Integration
-- Additive columns to payment_attempts for signature verification audit and verification timestamps

ALTER TABLE payment_attempts
    ADD COLUMN IF NOT EXISTS signature_verified BOOLEAN DEFAULT FALSE NOT NULL;

ALTER TABLE payment_attempts
    ADD COLUMN IF NOT EXISTS gateway_signature VARCHAR(256);

ALTER TABLE payment_attempts
    ADD COLUMN IF NOT EXISTS verified_at TIMESTAMP WITH TIME ZONE;

-- Add indexes for fast lookup by gateway order id and farmer id
CREATE INDEX IF NOT EXISTS idx_payment_attempts_gateway_order ON payment_attempts(gateway_order_id);
CREATE INDEX IF NOT EXISTS idx_payment_attempts_farmer ON payment_attempts(farmer_id);
