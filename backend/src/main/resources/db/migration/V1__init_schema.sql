-- =============================================================================
-- V1: Initial Schema for Pomegranate Crop Disease Detection & Advisory Platform
-- Target RDBMS: PostgreSQL 15+ / Compatible with H2 in PostgreSQL Mode
-- =============================================================================

CREATE TABLE IF NOT EXISTS users (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    phone_number VARCHAR(20),
    preferred_language VARCHAR(10) DEFAULT 'en' NOT NULL,
    role VARCHAR(30) DEFAULT 'ROLE_FARMER' NOT NULL,
    is_active BOOLEAN DEFAULT TRUE NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_users_username ON users(username);
CREATE INDEX IF NOT EXISTS idx_users_email ON users(email);
CREATE INDEX IF NOT EXISTS idx_users_role ON users(role);

CREATE TABLE IF NOT EXISTS scans (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    image_path VARCHAR(500) NOT NULL,
    organ_type VARCHAR(20) NOT NULL,
    plot_identifier VARCHAR(100),
    status VARCHAR(30) DEFAULT 'PENDING' NOT NULL,
    latitude DOUBLE PRECISION,
    longitude DOUBLE PRECISION,
    scanned_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT fk_scans_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_scans_user_id ON scans(user_id);
CREATE INDEX IF NOT EXISTS idx_scans_organ_type ON scans(organ_type);
CREATE INDEX IF NOT EXISTS idx_scans_scanned_at ON scans(scanned_at);
CREATE INDEX IF NOT EXISTS idx_scans_plot ON scans(plot_identifier);

CREATE TABLE IF NOT EXISTS predictions (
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

CREATE INDEX IF NOT EXISTS idx_predictions_scan_id ON predictions(scan_id);
CREATE INDEX IF NOT EXISTS idx_predictions_final_diagnosis ON predictions(final_diagnosis);
CREATE INDEX IF NOT EXISTS idx_predictions_is_uncertain ON predictions(is_uncertain);

CREATE TABLE IF NOT EXISTS severity_results (
    id BIGSERIAL PRIMARY KEY,
    scan_id BIGINT NOT NULL UNIQUE,
    affected_percentage DOUBLE PRECISION NOT NULL,
    severity_grade VARCHAR(30) NOT NULL,
    notes TEXT,
    calculated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT fk_severity_scan FOREIGN KEY (scan_id) REFERENCES scans(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_severity_scan_id ON severity_results(scan_id);
CREATE INDEX IF NOT EXISTS idx_severity_grade ON severity_results(severity_grade);

CREATE TABLE IF NOT EXISTS advisories (
    id BIGSERIAL PRIMARY KEY,
    disease_key VARCHAR(100) NOT NULL,
    organ_type VARCHAR(20) NOT NULL,
    language_code VARCHAR(10) NOT NULL,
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

CREATE INDEX IF NOT EXISTS idx_advisories_key_lang ON advisories(disease_key, language_code);

CREATE TABLE IF NOT EXISTS expert_reviews (
    id BIGSERIAL PRIMARY KEY,
    scan_id BIGINT NOT NULL,
    expert_user_id BIGINT NOT NULL,
    verified_disease_class VARCHAR(100) NOT NULL,
    review_status VARCHAR(30) DEFAULT 'APPROVED' NOT NULL,
    expert_comments TEXT,
    reviewed_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT fk_reviews_scan FOREIGN KEY (scan_id) REFERENCES scans(id) ON DELETE CASCADE,
    CONSTRAINT fk_reviews_expert FOREIGN KEY (expert_user_id) REFERENCES users(id) ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS idx_reviews_scan_id ON expert_reviews(scan_id);
CREATE INDEX IF NOT EXISTS idx_reviews_expert_id ON expert_reviews(expert_user_id);

CREATE TABLE IF NOT EXISTS model_evaluations (
    id BIGSERIAL PRIMARY KEY,
    model_name VARCHAR(100) NOT NULL,
    backbone_network VARCHAR(100) NOT NULL,
    dataset_split VARCHAR(50) NOT NULL,
    test_accuracy DOUBLE PRECISION NOT NULL,
    macro_precision DOUBLE PRECISION NOT NULL,
    macro_recall DOUBLE PRECISION NOT NULL,
    macro_f1 DOUBLE PRECISION NOT NULL,
    inference_latency_ms DOUBLE PRECISION NOT NULL,
    model_size_bytes BIGINT NOT NULL,
    per_class_metrics TEXT,
    confusion_matrix TEXT,
    evaluated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL
);

CREATE TABLE IF NOT EXISTS audit_logs (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT,
    action_type VARCHAR(50) NOT NULL,
    resource_type VARCHAR(50) NOT NULL,
    resource_id BIGINT,
    ip_address VARCHAR(45),
    details TEXT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT fk_audit_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_audit_user_id ON audit_logs(user_id);
CREATE INDEX IF NOT EXISTS idx_audit_action ON audit_logs(action_type);
CREATE INDEX IF NOT EXISTS idx_audit_created_at ON audit_logs(created_at);
