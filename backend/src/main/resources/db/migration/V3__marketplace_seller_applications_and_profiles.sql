-- =============================================================================
-- V3: Marketplace Phase 2 - Seller Applications, Profiles & Statutory Licensing
-- Target RDBMS: PostgreSQL 15+ / Compatible with H2 in PostgreSQL Mode
-- =============================================================================

CREATE TABLE IF NOT EXISTS seller_applications (
    id BIGSERIAL PRIMARY KEY,
    applicant_user_id BIGINT NOT NULL,
    business_name VARCHAR(150) NOT NULL,
    trade_license_number VARCHAR(100) NOT NULL UNIQUE,
    gstin VARCHAR(15),
    store_address VARCHAR(255) NOT NULL,
    district VARCHAR(100) NOT NULL,
    taluka VARCHAR(100) NOT NULL,
    pincode VARCHAR(10) NOT NULL,
    latitude DOUBLE PRECISION NOT NULL,
    longitude DOUBLE PRECISION NOT NULL,
    supports_delivery BOOLEAN DEFAULT FALSE NOT NULL,
    delivery_radius_km DOUBLE PRECISION DEFAULT 0.0 NOT NULL,
    application_status VARCHAR(30) DEFAULT 'SUBMITTED' NOT NULL,
    reviewed_by_admin_id BIGINT,
    admin_review_notes TEXT,
    reviewed_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT chk_app_status CHECK (application_status IN ('SUBMITTED', 'UNDER_REVIEW', 'APPROVED', 'REJECTED', 'SUSPENDED')),
    CONSTRAINT fk_seller_apps_user FOREIGN KEY (applicant_user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_seller_apps_admin FOREIGN KEY (reviewed_by_admin_id) REFERENCES users(id) ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_seller_apps_status ON seller_applications(application_status);
CREATE INDEX IF NOT EXISTS idx_seller_apps_user ON seller_applications(applicant_user_id);
CREATE INDEX IF NOT EXISTS idx_seller_apps_district_taluka ON seller_applications(district, taluka);

CREATE TABLE IF NOT EXISTS sellers (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    application_id BIGINT NOT NULL UNIQUE,
    business_name VARCHAR(150) NOT NULL,
    trade_license_number VARCHAR(100) NOT NULL UNIQUE,
    gstin VARCHAR(15),
    store_address VARCHAR(255) NOT NULL,
    district VARCHAR(100) NOT NULL,
    taluka VARCHAR(100) NOT NULL,
    pincode VARCHAR(10) NOT NULL,
    latitude DOUBLE PRECISION NOT NULL,
    longitude DOUBLE PRECISION NOT NULL,
    is_active BOOLEAN DEFAULT TRUE NOT NULL,
    supports_delivery BOOLEAN DEFAULT FALSE NOT NULL,
    delivery_radius_km DOUBLE PRECISION DEFAULT 0.0 NOT NULL,
    verified_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT fk_sellers_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE RESTRICT,
    CONSTRAINT fk_sellers_app FOREIGN KEY (application_id) REFERENCES seller_applications(id) ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS idx_sellers_user_id ON sellers(user_id);
CREATE INDEX IF NOT EXISTS idx_sellers_is_active ON sellers(is_active);
CREATE INDEX IF NOT EXISTS idx_sellers_district_taluka ON sellers(district, taluka);

CREATE TABLE IF NOT EXISTS seller_licenses (
    id BIGSERIAL PRIMARY KEY,
    application_id BIGINT,
    seller_id BIGINT,
    license_type VARCHAR(50) NOT NULL,
    license_number VARCHAR(100) NOT NULL,
    issuing_authority VARCHAR(150) NOT NULL,
    valid_from DATE NOT NULL,
    valid_until DATE NOT NULL,
    document_file_path VARCHAR(500) NOT NULL,
    is_verified BOOLEAN DEFAULT FALSE NOT NULL,
    verified_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT chk_license_type CHECK (license_type IN ('PESTICIDE_RETAIL', 'FERTILIZER_RETAIL', 'SEEDS_RETAIL', 'GENERAL_AGRI_INPUTS')),
    CONSTRAINT fk_licenses_app FOREIGN KEY (application_id) REFERENCES seller_applications(id) ON DELETE CASCADE,
    CONSTRAINT fk_licenses_seller FOREIGN KEY (seller_id) REFERENCES sellers(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_seller_licenses_app ON seller_licenses(application_id);
CREATE INDEX IF NOT EXISTS idx_seller_licenses_seller ON seller_licenses(seller_id);

