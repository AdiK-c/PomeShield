-- =============================================================================
-- Database Schema for Pomegranate Crop Disease Detection & Advisory Platform
-- Target RDBMS: PostgreSQL 15+ / Compatible with MySQL 8.0+
-- =============================================================================

-- Drop tables in reverse dependency order if resetting
DROP TABLE IF EXISTS audit_logs CASCADE;
DROP TABLE IF EXISTS expert_reviews CASCADE;
DROP TABLE IF EXISTS model_evaluations CASCADE;
DROP TABLE IF EXISTS advisories CASCADE;
DROP TABLE IF EXISTS severity_results CASCADE;
DROP TABLE IF EXISTS predictions CASCADE;
DROP TABLE IF EXISTS scans CASCADE;
DROP TABLE IF EXISTS users CASCADE;

-- 1. USERS TABLE
CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    phone_number VARCHAR(20),
    preferred_language VARCHAR(10) DEFAULT 'en' NOT NULL, -- 'en' or 'mr'
    role VARCHAR(30) DEFAULT 'ROLE_FARMER' NOT NULL,      -- 'ROLE_FARMER', 'ROLE_EXPERT', 'ROLE_ADMIN'
    is_active BOOLEAN DEFAULT TRUE NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL
);

CREATE INDEX idx_users_username ON users(username);
CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_role ON users(role);

-- 2. SCANS TABLE
CREATE TABLE scans (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    image_path VARCHAR(500) NOT NULL,
    organ_type VARCHAR(20) NOT NULL,                  -- 'LEAF', 'FRUIT'
    plot_identifier VARCHAR(100),                     -- Optional identifier for farmer tracking (e.g. "Plot-2 North")
    status VARCHAR(30) DEFAULT 'PENDING' NOT NULL,    -- 'PENDING', 'PROCESSING', 'COMPLETED', 'FAILED'
    latitude DOUBLE PRECISION,                        -- Optional GPS coordinate (with consent)
    longitude DOUBLE PRECISION,                       -- Optional GPS coordinate (with consent)
    scanned_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT fk_scans_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE INDEX idx_scans_user_id ON scans(user_id);
CREATE INDEX idx_scans_organ_type ON scans(organ_type);
CREATE INDEX idx_scans_scanned_at ON scans(scanned_at);
CREATE INDEX idx_scans_plot ON scans(plot_identifier);

-- 3. PREDICTIONS TABLE
CREATE TABLE predictions (
    id BIGSERIAL PRIMARY KEY,
    scan_id BIGINT NOT NULL UNIQUE,
    xgb_predicted_class VARCHAR(100) NOT NULL,
    xgb_confidence DOUBLE PRECISION NOT NULL,
    ridge_predicted_class VARCHAR(100) NOT NULL,
    ridge_confidence DOUBLE PRECISION NOT NULL,
    final_diagnosis VARCHAR(100) NOT NULL,
    classifiers_agreed BOOLEAN NOT NULL,
    is_uncertain BOOLEAN DEFAULT FALSE NOT NULL,
    uncertainty_reason TEXT,
    heatmap_path VARCHAR(500),
    evaluated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT fk_predictions_scan FOREIGN KEY (scan_id) REFERENCES scans(id) ON DELETE CASCADE
);

CREATE INDEX idx_predictions_scan_id ON predictions(scan_id);
CREATE INDEX idx_predictions_final_diagnosis ON predictions(final_diagnosis);
CREATE INDEX idx_predictions_is_uncertain ON predictions(is_uncertain);

-- 4. SEVERITY RESULTS TABLE
CREATE TABLE severity_results (
    id BIGSERIAL PRIMARY KEY,
    scan_id BIGINT NOT NULL UNIQUE,
    affected_percentage DOUBLE PRECISION NOT NULL,     -- 0.0 to 100.0%
    severity_grade VARCHAR(30) NOT NULL,             -- 'HEALTHY', 'MILD', 'MODERATE', 'SEVERE'
    notes TEXT,
    calculated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT fk_severity_scan FOREIGN KEY (scan_id) REFERENCES scans(id) ON DELETE CASCADE
);

CREATE INDEX idx_severity_scan_id ON severity_results(scan_id);
CREATE INDEX idx_severity_grade ON severity_results(severity_grade);

-- 5. ADVISORIES KNOWLEDGE TABLE
CREATE TABLE advisories (
    id BIGSERIAL PRIMARY KEY,
    disease_key VARCHAR(100) NOT NULL,                -- e.g. 'bacterial_blight', 'anthracnose', 'healthy'
    organ_type VARCHAR(20) NOT NULL,                  -- 'LEAF', 'FRUIT', 'ALL'
    language_code VARCHAR(10) NOT NULL,               -- 'en', 'mr'
    disease_common_name VARCHAR(150) NOT NULL,
    causal_organism VARCHAR(150),
    symptoms TEXT NOT NULL,
    preventive_measures TEXT NOT NULL,
    cultural_practices TEXT NOT NULL,
    management_guidance TEXT NOT NULL,
    trusted_source VARCHAR(255) NOT NULL,
    source_url VARCHAR(500),
    last_reviewed_date DATE NOT NULL,
    CONSTRAINT uq_advisories_key_lang UNIQUE (disease_key, language_code)
);

CREATE INDEX idx_advisories_key_lang ON advisories(disease_key, language_code);

-- 6. EXPERT REVIEWS TABLE
CREATE TABLE expert_reviews (
    id BIGSERIAL PRIMARY KEY,
    scan_id BIGINT NOT NULL,
    expert_user_id BIGINT NOT NULL,
    verified_disease_class VARCHAR(100) NOT NULL,
    review_status VARCHAR(30) DEFAULT 'APPROVED' NOT NULL, -- 'APPROVED', 'CORRECTED', 'REJECTED'
    expert_comments TEXT,
    reviewed_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT fk_reviews_scan FOREIGN KEY (scan_id) REFERENCES scans(id) ON DELETE CASCADE,
    CONSTRAINT fk_reviews_expert FOREIGN KEY (expert_user_id) REFERENCES users(id) ON DELETE RESTRICT
);

CREATE INDEX idx_reviews_scan_id ON expert_reviews(scan_id);
CREATE INDEX idx_reviews_expert_id ON expert_reviews(expert_user_id);

-- 7. MODEL EVALUATIONS TABLE
CREATE TABLE model_evaluations (
    id BIGSERIAL PRIMARY KEY,
    model_name VARCHAR(100) NOT NULL,                 -- 'XGBoost', 'Ridge_Classifier', 'Baseline_Linear'
    backbone_network VARCHAR(100) NOT NULL,           -- 'MobileNetV2'
    dataset_split VARCHAR(50) NOT NULL,               -- 'Test-Set-v1'
    test_accuracy DOUBLE PRECISION NOT NULL,
    macro_precision DOUBLE PRECISION NOT NULL,
    macro_recall DOUBLE PRECISION NOT NULL,
    macro_f1 DOUBLE PRECISION NOT NULL,
    inference_latency_ms DOUBLE PRECISION NOT NULL,
    model_size_bytes BIGINT NOT NULL,
    per_class_metrics JSONB,
    confusion_matrix JSONB,
    evaluated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL
);

-- 8. AUDIT LOGS TABLE
CREATE TABLE audit_logs (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT,
    action_type VARCHAR(50) NOT NULL,                 -- 'LOGIN', 'SCAN_SUBMIT', 'EXPERT_OVERRIDE', 'REPORT_DOWNLOAD'
    resource_type VARCHAR(50) NOT NULL,
    resource_id BIGINT,
    ip_address VARCHAR(45),
    details TEXT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT fk_audit_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
);

CREATE INDEX idx_audit_user_id ON audit_logs(user_id);
CREATE INDEX idx_audit_action ON audit_logs(action_type);
CREATE INDEX idx_audit_created_at ON audit_logs(created_at);
