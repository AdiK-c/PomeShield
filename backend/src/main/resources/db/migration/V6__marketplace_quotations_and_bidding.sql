-- =============================================================================
-- V6: Marketplace Phase 5 - Quotations, Revisions, Reservations, Orders & Payments
-- Target RDBMS: PostgreSQL 15+ / Compatible with H2 in PostgreSQL Mode
-- =============================================================================

-- 1. Alter Existing seller_inventories to add reserved_quantity and bounds
ALTER TABLE seller_inventories 
    ADD COLUMN IF NOT EXISTS reserved_quantity INTEGER DEFAULT 0 NOT NULL;

ALTER TABLE seller_inventories 
    DROP CONSTRAINT IF EXISTS chk_inventory_reserved_bounds;

ALTER TABLE seller_inventories 
    ADD CONSTRAINT chk_inventory_reserved_bounds 
    CHECK (stock_quantity >= 0 AND reserved_quantity >= 0 AND reserved_quantity <= stock_quantity);

ALTER TABLE treatment_requests 
    ADD COLUMN IF NOT EXISTS delivery_state_code VARCHAR(10);

ALTER TABLE sellers 
    ADD COLUMN IF NOT EXISTS gst_state_code VARCHAR(2);

-- 2. Statutory Tax Rates Table
CREATE TABLE IF NOT EXISTS statutory_tax_rates (
    id BIGSERIAL PRIMARY KEY,
    hsn_code VARCHAR(16) NOT NULL,
    jurisdiction_code VARCHAR(16) NOT NULL,
    cgst_rate NUMERIC(5, 2) NOT NULL CHECK (cgst_rate >= 0),
    sgst_rate NUMERIC(5, 2) NOT NULL CHECK (sgst_rate >= 0),
    igst_rate NUMERIC(5, 2) NOT NULL CHECK (igst_rate >= 0),
    valid_from DATE NOT NULL,
    valid_to DATE NOT NULL,
    validation_source VARCHAR(255) NOT NULL,
    approved_by_user_id BIGINT REFERENCES users(id) ON DELETE RESTRICT,
    approved_at TIMESTAMP WITH TIME ZONE,
    approval_status VARCHAR(32) DEFAULT 'PENDING' NOT NULL CHECK (approval_status IN ('PENDING', 'ACTIVE', 'SUPERSEDED')),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT chk_tax_rate_balance CHECK (igst_rate = cgst_rate + sgst_rate),
    CONSTRAINT chk_tax_validity_dates CHECK (valid_to >= valid_from)
);

CREATE INDEX IF NOT EXISTS idx_tax_hsn_jurisdiction ON statutory_tax_rates(hsn_code, jurisdiction_code, approval_status);

-- 3. Quotations Envelope Table
CREATE TABLE IF NOT EXISTS quotations (
    id BIGSERIAL PRIMARY KEY,
    treatment_request_id BIGINT NOT NULL,
    seller_id BIGINT NOT NULL,
    accepted_revision_number INTEGER,
    status VARCHAR(32) DEFAULT 'DRAFT' NOT NULL 
        CHECK (status IN ('DRAFT', 'SUBMITTED', 'ACCEPTED', 'REJECTED', 'WITHDRAWN', 'EXPIRED')),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT fk_quotation_seller_match 
        FOREIGN KEY (treatment_request_id, seller_id) 
        REFERENCES treatment_request_seller_matches (treatment_request_id, seller_id) 
        ON DELETE RESTRICT,
    CONSTRAINT uq_quotation_per_match UNIQUE (treatment_request_id, seller_id)
);

CREATE INDEX IF NOT EXISTS idx_accepted_quotation_per_tr 
    ON quotations (treatment_request_id, status);

CREATE INDEX IF NOT EXISTS idx_quotations_tr_id ON quotations(treatment_request_id);
CREATE INDEX IF NOT EXISTS idx_quotations_seller_id ON quotations(seller_id);
CREATE INDEX IF NOT EXISTS idx_quotations_status ON quotations(status);

-- 4. Quotation Revisions (Commercial Snapshots)
CREATE TABLE IF NOT EXISTS quotation_revisions (
    id BIGSERIAL PRIMARY KEY,
    quotation_id BIGINT NOT NULL REFERENCES quotations(id) ON DELETE RESTRICT,
    revision_number INTEGER NOT NULL CHECK (revision_number >= 1),
    status VARCHAR(32) DEFAULT 'DRAFT' NOT NULL 
        CHECK (status IN ('DRAFT', 'SUBMITTED', 'ACCEPTED', 'SUPERSEDED', 'REJECTED', 'WITHDRAWN', 'EXPIRED')),
    valid_until TIMESTAMP WITH TIME ZONE NOT NULL,
    currency VARCHAR(3) DEFAULT 'INR' NOT NULL CHECK (currency = 'INR'),
    subtotal NUMERIC(12, 2) DEFAULT 0.00 NOT NULL CHECK (subtotal >= 0),
    tax_total NUMERIC(12, 2) DEFAULT 0.00 NOT NULL CHECK (tax_total >= 0),
    delivery_charge NUMERIC(12, 2) DEFAULT 0.00 NOT NULL CHECK (delivery_charge >= 0),
    total_amount NUMERIC(12, 2) DEFAULT 0.00 NOT NULL CHECK (total_amount >= 0),
    notes TEXT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    submitted_at TIMESTAMP WITH TIME ZONE,
    CONSTRAINT uq_quotation_revision UNIQUE (quotation_id, revision_number)
);

CREATE INDEX IF NOT EXISTS idx_quotation_revisions_lookup ON quotation_revisions(quotation_id, revision_number, status);

-- 5. Quotation Revision Line Items (Commercial Snapshot Details)
CREATE TABLE IF NOT EXISTS quotation_revision_items (
    id BIGSERIAL PRIMARY KEY,
    quotation_id BIGINT NOT NULL,
    revision_number INTEGER NOT NULL,
    seller_inventory_id BIGINT NOT NULL REFERENCES seller_inventories(id) ON DELETE RESTRICT,
    product_id BIGINT NOT NULL REFERENCES products(id) ON DELETE RESTRICT,
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    unit_price NUMERIC(10, 2) NOT NULL CHECK (unit_price > 0),
    hsn_code VARCHAR(16) NOT NULL,
    tax_jurisdiction VARCHAR(16) DEFAULT 'DEFAULT' NOT NULL,
    cgst_rate NUMERIC(5, 2) DEFAULT 0.00 NOT NULL CHECK (cgst_rate >= 0),
    sgst_rate NUMERIC(5, 2) DEFAULT 0.00 NOT NULL CHECK (sgst_rate >= 0),
    utgst_rate NUMERIC(5, 2) DEFAULT 0.00 NOT NULL CHECK (utgst_rate >= 0),
    igst_rate NUMERIC(5, 2) DEFAULT 0.00 NOT NULL CHECK (igst_rate >= 0),
    tax_amount NUMERIC(10, 2) DEFAULT 0.00 NOT NULL CHECK (tax_amount >= 0),
    line_total NUMERIC(12, 2) NOT NULL CHECK (line_total > 0),
    CONSTRAINT fk_rev_item_revision 
        FOREIGN KEY (quotation_id, revision_number) 
        REFERENCES quotation_revisions (quotation_id, revision_number) 
        ON DELETE RESTRICT,
    CONSTRAINT chk_rev_item_tax_separation CHECK (
        (igst_rate = 0.00 AND cgst_rate >= 0.00 AND sgst_rate >= 0.00 AND utgst_rate = 0.00) OR
        (igst_rate = 0.00 AND cgst_rate >= 0.00 AND sgst_rate = 0.00 AND utgst_rate >= 0.00) OR
        (igst_rate > 0.00 AND cgst_rate = 0.00 AND sgst_rate = 0.00 AND utgst_rate = 0.00)
    ),
    CONSTRAINT uq_rev_item_inventory 
        UNIQUE (quotation_id, revision_number, seller_inventory_id)
);

CREATE INDEX IF NOT EXISTS idx_rev_items_inventory ON quotation_revision_items(seller_inventory_id);

-- 6. Orders Table
CREATE TABLE IF NOT EXISTS orders (
    id BIGSERIAL PRIMARY KEY,
    order_number VARCHAR(64) NOT NULL UNIQUE,
    quotation_id BIGINT NOT NULL,
    accepted_revision_number INTEGER NOT NULL,
    farmer_user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    seller_id BIGINT NOT NULL REFERENCES sellers(id) ON DELETE RESTRICT,
    total_amount_in_paise BIGINT NOT NULL CHECK (total_amount_in_paise > 0),
    paid_amount_in_paise BIGINT DEFAULT 0 NOT NULL CHECK (paid_amount_in_paise >= 0),
    currency VARCHAR(3) DEFAULT 'INR' NOT NULL CHECK (currency = 'INR'),
    payment_status VARCHAR(32) DEFAULT 'PENDING' NOT NULL CHECK (payment_status IN (
        'PENDING', 'PAID', 'OFFLINE_SETTLEMENT_CONFIRMED', 'PARTIALLY_REFUNDED', 'REFUNDED', 'FAILED'
    )),
    fulfillment_status VARCHAR(32) DEFAULT 'CREATED' NOT NULL CHECK (fulfillment_status IN (
        'CREATED', 'CONFIRMED', 'READY_FOR_PICKUP', 'DISPATCHED', 'DELIVERED', 'CANCELLED', 'RETURN_INITIATED', 'RETURNED'
    )),
    shipping_address VARCHAR(255),
    contact_phone VARCHAR(20),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT uq_order_revision UNIQUE (id, quotation_id, accepted_revision_number),
    CONSTRAINT fk_order_revision 
        FOREIGN KEY (quotation_id, accepted_revision_number) 
        REFERENCES quotation_revisions (quotation_id, revision_number) 
        ON DELETE RESTRICT,
    CONSTRAINT chk_order_paid_bounds CHECK (paid_amount_in_paise <= total_amount_in_paise)
);

CREATE INDEX IF NOT EXISTS idx_orders_farmer ON orders(farmer_user_id);
CREATE INDEX IF NOT EXISTS idx_orders_seller ON orders(seller_id);
CREATE INDEX IF NOT EXISTS idx_orders_payment_status ON orders(payment_status);

-- 7. Inventory Reservations
CREATE TABLE IF NOT EXISTS inventory_reservations (
    id BIGSERIAL PRIMARY KEY,
    quotation_id BIGINT NOT NULL,
    revision_number INTEGER NOT NULL,
    seller_inventory_id BIGINT NOT NULL,
    reserved_quantity INTEGER NOT NULL CHECK (reserved_quantity > 0),
    status VARCHAR(32) DEFAULT 'ACTIVE' NOT NULL 
        CHECK (status IN ('ACTIVE', 'CONVERTED_TO_ORDER', 'RELEASED_EXPIRED', 'RELEASED_CANCELLED')),
    order_id BIGINT REFERENCES orders(id) ON DELETE RESTRICT,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT uq_reservation_composite UNIQUE (quotation_id, revision_number, seller_inventory_id, id),
    CONSTRAINT fk_res_rev_item 
        FOREIGN KEY (quotation_id, revision_number, seller_inventory_id) 
        REFERENCES quotation_revision_items (quotation_id, revision_number, seller_inventory_id) 
        ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS idx_active_reservation_per_line_item 
    ON inventory_reservations (quotation_id, revision_number, seller_inventory_id, status);

CREATE INDEX IF NOT EXISTS idx_reservations_order_id ON inventory_reservations(order_id);
CREATE INDEX IF NOT EXISTS idx_reservations_status_expires ON inventory_reservations(status, expires_at);

-- 8. Order Items (Relational Linkage to Reservation & Revision Line Item)
CREATE TABLE IF NOT EXISTS order_items (
    id BIGSERIAL PRIMARY KEY,
    order_id BIGINT NOT NULL,
    reservation_id BIGINT NOT NULL UNIQUE,
    quotation_id BIGINT NOT NULL,
    revision_number INTEGER NOT NULL,
    seller_inventory_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL REFERENCES products(id) ON DELETE RESTRICT,
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    unit_price NUMERIC(10, 2) NOT NULL CHECK (unit_price > 0),
    hsn_code VARCHAR(16) NOT NULL,
    tax_jurisdiction VARCHAR(16) DEFAULT 'DEFAULT' NOT NULL,
    cgst_rate NUMERIC(5, 2) DEFAULT 0.00 NOT NULL CHECK (cgst_rate >= 0),
    sgst_rate NUMERIC(5, 2) DEFAULT 0.00 NOT NULL CHECK (sgst_rate >= 0),
    utgst_rate NUMERIC(5, 2) DEFAULT 0.00 NOT NULL CHECK (utgst_rate >= 0),
    igst_rate NUMERIC(5, 2) DEFAULT 0.00 NOT NULL CHECK (igst_rate >= 0),
    tax_amount NUMERIC(10, 2) DEFAULT 0.00 NOT NULL CHECK (tax_amount >= 0),
    line_total NUMERIC(12, 2) NOT NULL CHECK (line_total > 0),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT chk_order_item_tax_separation CHECK (
        (igst_rate = 0.00 AND cgst_rate >= 0.00 AND sgst_rate >= 0.00 AND utgst_rate = 0.00) OR
        (igst_rate = 0.00 AND cgst_rate >= 0.00 AND sgst_rate = 0.00 AND utgst_rate >= 0.00) OR
        (igst_rate > 0.00 AND cgst_rate = 0.00 AND sgst_rate = 0.00 AND utgst_rate = 0.00)
    ),
    CONSTRAINT fk_order_item_parent_order 
        FOREIGN KEY (order_id, quotation_id, revision_number) 
        REFERENCES orders (id, quotation_id, accepted_revision_number) 
        ON DELETE RESTRICT,
    CONSTRAINT fk_order_item_rev_item 
        FOREIGN KEY (quotation_id, revision_number, seller_inventory_id) 
        REFERENCES quotation_revision_items (quotation_id, revision_number, seller_inventory_id) 
        ON DELETE RESTRICT,
    CONSTRAINT fk_order_item_reservation 
        FOREIGN KEY (quotation_id, revision_number, seller_inventory_id, reservation_id) 
        REFERENCES inventory_reservations (quotation_id, revision_number, seller_inventory_id, id) 
        ON DELETE RESTRICT,
    CONSTRAINT uq_order_inventory_item UNIQUE (order_id, seller_inventory_id)
);

CREATE INDEX IF NOT EXISTS idx_order_items_order ON order_items(order_id);

-- 9. Payment Attempts (5-Dimensional State Separation)
CREATE TABLE IF NOT EXISTS payment_attempts (
    id BIGSERIAL PRIMARY KEY,
    order_id BIGINT NOT NULL REFERENCES orders(id) ON DELETE RESTRICT,
    quotation_id BIGINT NOT NULL REFERENCES quotations(id) ON DELETE RESTRICT,
    farmer_id BIGINT NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    seller_id BIGINT NOT NULL REFERENCES sellers(id) ON DELETE RESTRICT,
    idempotency_key UUID NOT NULL,
    payment_method VARCHAR(32) DEFAULT 'ONLINE_GATEWAY' NOT NULL CHECK (payment_method IN (
        'ONLINE_GATEWAY', 'ONLINE_UPI', 'ONLINE_CARD', 'ONLINE_NETBANKING'
    )),
    gateway_name VARCHAR(32) DEFAULT 'RAZORPAY' NOT NULL,
    gateway_order_id VARCHAR(128),
    gateway_payment_id VARCHAR(128),
    amount_in_paise BIGINT NOT NULL CHECK (amount_in_paise > 0),
    currency VARCHAR(3) DEFAULT 'INR' NOT NULL CHECK (currency = 'INR'),
    gateway_capture_status VARCHAR(32) DEFAULT 'PENDING' NOT NULL CHECK (gateway_capture_status IN (
        'NOT_APPLICABLE', 'PENDING', 'AUTHORIZED', 'CAPTURED', 'FAILED'
    )),
    reconciliation_status VARCHAR(48) DEFAULT 'MATCHED' NOT NULL CHECK (reconciliation_status IN (
        'MATCHED', 'GATEWAY_TIMEOUT_PENDING_POLL', 'AMOUNT_MISMATCH', 'CURRENCY_MISMATCH', 
        'STOCK_DEPLETED_ON_LATE_CAPTURE', 'RECONCILED_MANUALLY'
    )),
    refund_status VARCHAR(32) DEFAULT 'NONE' NOT NULL CHECK (refund_status IN (
        'NONE', 'REFUND_INITIATED', 'PARTIALLY_REFUNDED', 'REFUNDED', 'REFUND_FAILED'
    )),
    failure_reason TEXT,
    reconciled_at TIMESTAMP WITH TIME ZONE,
    reconciliation_notes TEXT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT uq_payment_attempt_idempotency UNIQUE (idempotency_key),
    CONSTRAINT uq_payment_attempt_gateway_order UNIQUE (gateway_name, gateway_order_id)
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_payment_attempt_provider_payment 
    ON payment_attempts (gateway_name, gateway_payment_id);

CREATE INDEX IF NOT EXISTS idx_payment_attempts_order ON payment_attempts(order_id);

-- 10. Payment Outbox
CREATE TABLE IF NOT EXISTS payment_outbox (
    id BIGSERIAL PRIMARY KEY,
    payment_attempt_id BIGINT NOT NULL REFERENCES payment_attempts(id) ON DELETE RESTRICT,
    task_type VARCHAR(48) NOT NULL CHECK (task_type IN (
        'DISPATCH_CREATE_ORDER', 'DISPATCH_REFUND', 'RECONCILE_STATUS'
    )),
    outbox_key VARCHAR(128) NOT NULL,
    status VARCHAR(32) DEFAULT 'PENDING' NOT NULL CHECK (status IN (
        'PENDING', 'PROCESSING', 'COMPLETED', 'FAILED_RETRYABLE', 'FAILED_TERMINAL'
    )),
    retry_count INTEGER DEFAULT 0 NOT NULL CHECK (retry_count >= 0),
    max_retries INTEGER DEFAULT 5 NOT NULL CHECK (max_retries > 0),
    next_attempt_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    lease_token UUID,
    lease_expires_at TIMESTAMP WITH TIME ZONE,
    last_error_code VARCHAR(64),
    last_error_message TEXT,
    completed_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT uq_payment_outbox_key UNIQUE (outbox_key)
);

CREATE INDEX IF NOT EXISTS idx_payment_outbox_due 
    ON payment_outbox (status, next_attempt_at, lease_expires_at);

-- 11. Immutable Payment Events Evidence Ledger
CREATE TABLE IF NOT EXISTS payment_events (
    id BIGSERIAL PRIMARY KEY,
    gateway_name VARCHAR(32) NOT NULL,
    event_id VARCHAR(128) NOT NULL,
    event_type VARCHAR(64) NOT NULL,
    gateway_order_id VARCHAR(128),
    gateway_payment_id VARCHAR(128),
    amount_in_paise BIGINT NOT NULL,
    currency VARCHAR(3) DEFAULT 'INR' NOT NULL,
    signature_verified BOOLEAN NOT NULL,
    payload JSONB NOT NULL,
    received_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT uq_payment_event_provider UNIQUE (gateway_name, event_id)
);

CREATE INDEX IF NOT EXISTS idx_payment_events_gw_order ON payment_events(gateway_order_id);

-- 12. Payment Event Processing State Ledger
CREATE TABLE IF NOT EXISTS payment_event_processing (
    id BIGSERIAL PRIMARY KEY,
    payment_event_id BIGINT NOT NULL REFERENCES payment_events(id) ON DELETE RESTRICT,
    status VARCHAR(32) DEFAULT 'RECEIVED' NOT NULL CHECK (status IN (
        'RECEIVED', 'READY', 'PROCESSING', 'PROCESSED', 'FAILED_RETRYABLE', 'FAILED_TERMINAL'
    )),
    attempt_count INTEGER DEFAULT 0 NOT NULL CHECK (attempt_count >= 0),
    lease_token UUID,
    lease_expires_at TIMESTAMP WITH TIME ZONE,
    last_error_code VARCHAR(64),
    last_error_message TEXT,
    started_at TIMESTAMP WITH TIME ZONE,
    completed_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT uq_event_processing UNIQUE (payment_event_id)
);

CREATE INDEX IF NOT EXISTS idx_event_processing_reclaim 
    ON payment_event_processing (status, lease_expires_at);

-- 13. Immutable Reconciliation Discrepancies
CREATE TABLE IF NOT EXISTS payment_reconciliation_discrepancies (
    id BIGSERIAL PRIMARY KEY,
    payment_attempt_id BIGINT NOT NULL REFERENCES payment_attempts(id) ON DELETE RESTRICT,
    event_id VARCHAR(128),
    mismatch_type VARCHAR(64) NOT NULL CHECK (mismatch_type IN (
        'AMOUNT_MISMATCH', 'CURRENCY_MISMATCH', 'STOCK_DEPLETED_ON_LATE_CAPTURE', 
        'GATEWAY_STATUS_MISMATCH', 'DUPLICATE_PAYMENT_DIFFERENT_EVENTS'
    )),
    expected_value TEXT NOT NULL,
    received_value TEXT NOT NULL,
    raw_payload JSONB NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL
);

-- 14. Append-Only Reconciliation Resolutions
CREATE TABLE IF NOT EXISTS payment_reconciliation_resolutions (
    id BIGSERIAL PRIMARY KEY,
    discrepancy_id BIGINT NOT NULL REFERENCES payment_reconciliation_discrepancies(id) ON DELETE RESTRICT,
    action_taken VARCHAR(64) NOT NULL CHECK (action_taken IN (
        'TRIGGERED_AUTOMATED_REFUND', 'MANUAL_OVERRIDE_CONFIRMED', 'FORCE_REFUND', 'IGNORED_AS_BENIGN_DUPLICATE'
    )),
    resolution_result VARCHAR(64) NOT NULL,
    supporting_evidence_url VARCHAR(255),
    resolved_by_user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    resolution_notes TEXT NOT NULL,
    resolved_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL
);

-- 15. Append-Only Reconciliation Corrections
CREATE TABLE IF NOT EXISTS payment_reconciliation_corrections (
    id BIGSERIAL PRIMARY KEY,
    prior_resolution_id BIGINT NOT NULL REFERENCES payment_reconciliation_resolutions(id) ON DELETE RESTRICT,
    correction_type VARCHAR(64) NOT NULL,
    correction_reason TEXT NOT NULL,
    corrected_by_user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    corrected_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL
);

-- 16. Refund Records (Supporting Multiple Partial Refunds)
CREATE TABLE IF NOT EXISTS payment_refund_records (
    id BIGSERIAL PRIMARY KEY,
    payment_attempt_id BIGINT NOT NULL REFERENCES payment_attempts(id) ON DELETE RESTRICT,
    refund_request_id UUID NOT NULL UNIQUE,
    gateway_refund_id VARCHAR(128),
    amount_in_paise BIGINT NOT NULL CHECK (amount_in_paise > 0),
    currency VARCHAR(3) DEFAULT 'INR' NOT NULL CHECK (currency = 'INR'),
    reason VARCHAR(64) NOT NULL CHECK (reason IN (
        'STOCK_DEPLETED_LATE_PAYMENT', 'CUSTOMER_RETURN', 'ORDER_CANCELLED', 'SELLER_DEFICIT'
    )),
    status VARCHAR(32) DEFAULT 'INITIATED' NOT NULL CHECK (status IN (
        'INITIATED', 'SUBMITTED_TO_GATEWAY', 'SUCCEEDED', 'FAILED'
    )),
    gateway_response JSONB,
    initiated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    completed_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_refund_provider_id 
    ON payment_refund_records (gateway_refund_id);

-- 17. Offline Settlement Receipts
CREATE TABLE IF NOT EXISTS order_settlement_receipts (
    id BIGSERIAL PRIMARY KEY,
    order_id BIGINT NOT NULL REFERENCES orders(id) ON DELETE RESTRICT,
    seller_id BIGINT NOT NULL REFERENCES sellers(id) ON DELETE RESTRICT,
    settlement_type VARCHAR(32) NOT NULL CHECK (settlement_type IN (
        'UPI_DIRECT', 'BANK_TRANSFER_NEFT_RTGS', 'CASH_ON_DELIVERY'
    )),
    settlement_reference VARCHAR(64) NOT NULL,
    amount_in_paise BIGINT NOT NULL CHECK (amount_in_paise > 0),
    currency VARCHAR(3) DEFAULT 'INR' NOT NULL CHECK (currency = 'INR'),
    confirmed_by_user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    receipt_document_url VARCHAR(255),
    confirmed_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT uq_settlement_reference UNIQUE (settlement_type, settlement_reference)
);

-- 18. Offline Settlement Disputes Ledger
CREATE TABLE IF NOT EXISTS order_settlement_disputes (
    id BIGSERIAL PRIMARY KEY,
    receipt_id BIGINT NOT NULL REFERENCES order_settlement_receipts(id) ON DELETE RESTRICT,
    dispute_reason TEXT NOT NULL,
    raised_by_user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    dispute_status VARCHAR(32) DEFAULT 'OPEN' NOT NULL CHECK (dispute_status IN ('OPEN', 'RESOLVED', 'REJECTED')),
    resolved_by_user_id BIGINT REFERENCES users(id) ON DELETE RESTRICT,
    resolution_notes TEXT,
    raised_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    resolved_at TIMESTAMP WITH TIME ZONE
);

-- 19. Marketplace Notifications
CREATE TABLE IF NOT EXISTS marketplace_notifications (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    recipient_role VARCHAR(50),
    event_type VARCHAR(100) NOT NULL,
    title VARCHAR(255) NOT NULL,
    message TEXT NOT NULL,
    related_entity_type VARCHAR(100),
    related_entity_id BIGINT,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    read_at TIMESTAMP WITH TIME ZONE
);

CREATE INDEX IF NOT EXISTS idx_notifications_user_unread ON marketplace_notifications (user_id, is_read, created_at DESC);

