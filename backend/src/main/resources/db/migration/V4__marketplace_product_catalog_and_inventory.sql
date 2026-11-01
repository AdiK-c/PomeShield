-- =============================================================================
-- V4: Marketplace Phase 3 - Governed Product Catalog & Seller Inventory
-- Target RDBMS: PostgreSQL 15+ / Compatible with H2 in PostgreSQL Mode
-- =============================================================================

CREATE TABLE IF NOT EXISTS product_categories (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    code VARCHAR(50) NOT NULL UNIQUE,
    governing_statute VARCHAR(100),
    requires_statutory_license BOOLEAN DEFAULT FALSE NOT NULL,
    description TEXT,
    is_active BOOLEAN DEFAULT TRUE NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_product_categories_code ON product_categories(code);
CREATE INDEX IF NOT EXISTS idx_product_categories_active ON product_categories(is_active);

CREATE TABLE IF NOT EXISTS products (
    id BIGSERIAL PRIMARY KEY,
    category_id BIGINT NOT NULL,
    seller_id BIGINT,
    brand_name VARCHAR(150) NOT NULL,
    generic_chemical_name VARCHAR(200) NOT NULL,
    manufacturer VARCHAR(150) NOT NULL,
    regulatory_registration_number VARCHAR(100),
    target_crop VARCHAR(100) DEFAULT 'Pomegranate' NOT NULL,
    toxicity_classification VARCHAR(50),
    requires_prescription BOOLEAN DEFAULT FALSE NOT NULL,
    standard_pack_size VARCHAR(50) NOT NULL,
    is_active BOOLEAN DEFAULT TRUE NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT chk_toxicity_classification CHECK (toxicity_classification IN ('GREEN_BAND', 'BLUE_BAND', 'YELLOW_BAND', 'RED_BAND', 'NOT_APPLICABLE')),
    CONSTRAINT fk_products_category FOREIGN KEY (category_id) REFERENCES product_categories(id) ON DELETE RESTRICT,
    CONSTRAINT fk_products_seller FOREIGN KEY (seller_id) REFERENCES sellers(id) ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_products_category ON products(category_id);
CREATE INDEX IF NOT EXISTS idx_products_seller ON products(seller_id);
CREATE INDEX IF NOT EXISTS idx_products_target_crop ON products(target_crop);
CREATE INDEX IF NOT EXISTS idx_products_is_active ON products(is_active);

CREATE TABLE IF NOT EXISTS product_label_instructions (
    id BIGSERIAL PRIMARY KEY,
    product_id BIGINT NOT NULL,
    target_disease_or_pest VARCHAR(100) NOT NULL,
    recommended_dosage VARCHAR(150) NOT NULL,
    waiting_period_days_phi INTEGER DEFAULT 0 NOT NULL,
    contraindications TEXT,
    application_method VARCHAR(100) NOT NULL,
    validation_source VARCHAR(150) DEFAULT 'Pending Agronomic Expert Validation' NOT NULL,
    CONSTRAINT fk_label_instructions_product FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_label_instructions_product ON product_label_instructions(product_id);
CREATE INDEX IF NOT EXISTS idx_label_instructions_disease ON product_label_instructions(target_disease_or_pest);

CREATE TABLE IF NOT EXISTS seller_category_authorizations (
    id BIGSERIAL PRIMARY KEY,
    seller_id BIGINT NOT NULL,
    category_id BIGINT NOT NULL,
    license_id BIGINT,
    authorized_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    is_active BOOLEAN DEFAULT TRUE NOT NULL,
    CONSTRAINT fk_seller_cat_auth_seller FOREIGN KEY (seller_id) REFERENCES sellers(id) ON DELETE CASCADE,
    CONSTRAINT fk_seller_cat_auth_category FOREIGN KEY (category_id) REFERENCES product_categories(id) ON DELETE CASCADE,
    CONSTRAINT fk_seller_cat_auth_license FOREIGN KEY (license_id) REFERENCES seller_licenses(id) ON DELETE SET NULL,
    CONSTRAINT uk_seller_category_auth UNIQUE (seller_id, category_id)
);

CREATE INDEX IF NOT EXISTS idx_seller_cat_auth_seller ON seller_category_authorizations(seller_id);
CREATE INDEX IF NOT EXISTS idx_seller_cat_auth_category ON seller_category_authorizations(category_id);

CREATE TABLE IF NOT EXISTS seller_inventories (
    id BIGSERIAL PRIMARY KEY,
    seller_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    stock_quantity INTEGER DEFAULT 0 NOT NULL,
    unit_of_measure VARCHAR(20) NOT NULL,
    mrp_inr NUMERIC(10, 2) NOT NULL,
    selling_price_inr NUMERIC(10, 2) NOT NULL,
    batch_number VARCHAR(100),
    manufacturing_date DATE,
    expiry_date DATE,
    is_available BOOLEAN DEFAULT TRUE NOT NULL,
    last_stock_updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    version BIGINT DEFAULT 0 NOT NULL,
    CONSTRAINT chk_inventory_stock CHECK (stock_quantity >= 0),
    CONSTRAINT chk_inventory_mrp CHECK (mrp_inr > 0),
    CONSTRAINT chk_inventory_selling_price CHECK (selling_price_inr > 0 AND selling_price_inr <= mrp_inr),
    CONSTRAINT fk_inventories_seller FOREIGN KEY (seller_id) REFERENCES sellers(id) ON DELETE CASCADE,
    CONSTRAINT fk_inventories_product FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE,
    CONSTRAINT uk_seller_inventory_product UNIQUE (seller_id, product_id)
);

CREATE INDEX IF NOT EXISTS idx_seller_inventories_seller ON seller_inventories(seller_id);
CREATE INDEX IF NOT EXISTS idx_seller_inventories_product ON seller_inventories(product_id);
CREATE INDEX IF NOT EXISTS idx_seller_inventories_available ON seller_inventories(is_available);

-- =============================================================================
-- Seed Initial Product Categories
-- =============================================================================
INSERT INTO product_categories (name, code, governing_statute, requires_statutory_license, description, is_active)
VALUES
    ('Crop Protection (Pesticides/Fungicides)', 'PESTICIDES_FUNGICIDES', 'Insecticides Act 1968', TRUE, 'Chemical crop protection formulations including insecticides and fungicides', TRUE),
    ('Fertilizers', 'FERTILIZERS', 'Fertilizer Control Order 1985', TRUE, 'Macro-nutrient chemical and organic fertilizers', TRUE),
    ('Micronutrients', 'MICRONUTRIENTS', 'Fertilizer Control Order 1985', TRUE, 'Soil and foliar trace element supplements', TRUE),
    ('Bio-stimulants', 'BIO_STIMULANTS', 'State Horticultural Guidelines', FALSE, 'Seaweed, humic, and plant extract growth stimulants', TRUE),
    ('Other Agricultural Inputs', 'OTHER_INPUTS', 'State Horticultural Guidelines', FALSE, 'Pheromone traps, pruning tools, and orchard maintenance supplies', TRUE);

