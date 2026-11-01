-- =============================================================================
-- V5: Marketplace Phase 4 - Farmer Treatment Requests, Granular Consent & Seller Matching
-- Target RDBMS: PostgreSQL 15+ / Compatible with H2 in PostgreSQL Mode
-- =============================================================================

CREATE TABLE IF NOT EXISTS treatment_requests (
    id BIGSERIAL PRIMARY KEY,
    farmer_user_id BIGINT NOT NULL,
    originating_scan_id BIGINT,
    required_category_id BIGINT NOT NULL,
    target_disease_key VARCHAR(100),
    crop_stage VARCHAR(50),
    orchard_area_acres DOUBLE PRECISION,
    problem_description TEXT NOT NULL,
    quantity_needed VARCHAR(100),
    preferred_fulfillment_mode VARCHAR(30) DEFAULT 'ANY' NOT NULL,
    delivery_district VARCHAR(100) NOT NULL,
    delivery_taluka VARCHAR(100) NOT NULL,
    delivery_pincode VARCHAR(10) NOT NULL,
    urgency_level VARCHAR(20) DEFAULT 'NORMAL' NOT NULL,
    status VARCHAR(30) DEFAULT 'MATCHING' NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT chk_tr_fulfillment_mode CHECK (preferred_fulfillment_mode IN ('PICKUP', 'DELIVERY', 'ANY')),
    CONSTRAINT chk_tr_urgency CHECK (urgency_level IN ('LOW', 'NORMAL', 'HIGH', 'EMERGENCY')),
    CONSTRAINT chk_tr_status CHECK (status IN ('MATCHING', 'CONSENT_GRANTED', 'OFFERS_OPEN', 'CLOSED', 'CANCELLED')),
    CONSTRAINT fk_tr_farmer FOREIGN KEY (farmer_user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_tr_scan FOREIGN KEY (originating_scan_id) REFERENCES scans(id) ON DELETE SET NULL,
    CONSTRAINT fk_tr_category FOREIGN KEY (required_category_id) REFERENCES product_categories(id) ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS idx_tr_farmer_user_id ON treatment_requests(farmer_user_id);
CREATE INDEX IF NOT EXISTS idx_tr_status ON treatment_requests(status);
CREATE INDEX IF NOT EXISTS idx_tr_category_id ON treatment_requests(required_category_id);
CREATE INDEX IF NOT EXISTS idx_tr_district_taluka ON treatment_requests(delivery_district, delivery_taluka);
CREATE INDEX IF NOT EXISTS idx_tr_scan_id ON treatment_requests(originating_scan_id);

CREATE TABLE IF NOT EXISTS farmer_consents (
    id BIGSERIAL PRIMARY KEY,
    treatment_request_id BIGINT NOT NULL,
    farmer_user_id BIGINT NOT NULL,
    purpose VARCHAR(255) DEFAULT 'Seller Treatment Quotation and Sourcing' NOT NULL,
    share_problem_description BOOLEAN DEFAULT TRUE NOT NULL,
    share_location BOOLEAN DEFAULT TRUE NOT NULL,
    share_phone_number BOOLEAN DEFAULT FALSE NOT NULL,
    share_exact_address BOOLEAN DEFAULT FALSE NOT NULL,
    share_diagnosis_summary BOOLEAN DEFAULT FALSE NOT NULL,
    share_crop_images BOOLEAN DEFAULT FALSE NOT NULL,
    status VARCHAR(30) DEFAULT 'ACTIVE' NOT NULL,
    ip_address VARCHAR(45),
    granted_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    revoked_at TIMESTAMP WITH TIME ZONE,
    revocation_reason TEXT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT chk_consent_status CHECK (status IN ('ACTIVE', 'REVOKED', 'EXPIRED')),
    CONSTRAINT fk_consent_tr FOREIGN KEY (treatment_request_id) REFERENCES treatment_requests(id) ON DELETE CASCADE,
    CONSTRAINT fk_consent_farmer FOREIGN KEY (farmer_user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_consent_tr_id ON farmer_consents(treatment_request_id);
CREATE INDEX IF NOT EXISTS idx_consent_farmer_user_id ON farmer_consents(farmer_user_id);
CREATE INDEX IF NOT EXISTS idx_consent_status ON farmer_consents(status);

CREATE TABLE IF NOT EXISTS treatment_request_seller_matches (
    id BIGSERIAL PRIMARY KEY,
    treatment_request_id BIGINT NOT NULL,
    seller_id BIGINT NOT NULL,
    matched_category_id BIGINT NOT NULL,
    match_status VARCHAR(30) DEFAULT 'MATCHED' NOT NULL,
    distance_km DOUBLE PRECISION,
    seller_response_notes TEXT,
    seller_responded_at TIMESTAMP WITH TIME ZONE,
    matched_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT chk_match_status CHECK (match_status IN ('MATCHED', 'INTERESTED', 'DECLINED')),
    CONSTRAINT fk_match_tr FOREIGN KEY (treatment_request_id) REFERENCES treatment_requests(id) ON DELETE CASCADE,
    CONSTRAINT fk_match_seller FOREIGN KEY (seller_id) REFERENCES sellers(id) ON DELETE CASCADE,
    CONSTRAINT fk_match_category FOREIGN KEY (matched_category_id) REFERENCES product_categories(id) ON DELETE RESTRICT,
    CONSTRAINT uk_tr_seller_match UNIQUE (treatment_request_id, seller_id)
);

CREATE INDEX IF NOT EXISTS idx_matches_tr_id ON treatment_request_seller_matches(treatment_request_id);
CREATE INDEX IF NOT EXISTS idx_matches_seller_id ON treatment_request_seller_matches(seller_id);
CREATE INDEX IF NOT EXISTS idx_matches_status ON treatment_request_seller_matches(match_status);

