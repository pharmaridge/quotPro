-- AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
-- SiteSabi Turso DB (libSQL / SQLite) Schema
-- Stores high-read, high-write Marketplace Data:
--   1. seller_products (Materials Place live inventory & pricing)
--   2. directory_ratings (Strictly 1 rating per user or device — no instant replies; WhatsApp & Call only)
--   3. material_price_change_events (Logs seller price updates for Pro Price-Change Alerts)
--
-- Auth, accounts, devices, subscriptions, tool listings, flash deals, advert targeting,
-- and quota enforcement remain on Supabase PostgreSQL.

PRAGMA foreign_keys = ON;

-- 1. Building-Material Products (Materials Place)
CREATE TABLE IF NOT EXISTS seller_products (
    product_uid TEXT PRIMARY KEY,
    seller_user_id TEXT NOT NULL,
    seller_business_name TEXT NOT NULL DEFAULT '',
    attendant_name TEXT NOT NULL DEFAULT '',
    shop_number TEXT NOT NULL DEFAULT '',
    business_phone TEXT NOT NULL DEFAULT '',
    whatsapp_number TEXT NOT NULL DEFAULT '',
    contact_numbers TEXT NOT NULL DEFAULT '',
    contact_email TEXT NOT NULL DEFAULT '',
    business_address TEXT NOT NULL DEFAULT '',
    state TEXT NOT NULL DEFAULT '',
    lga TEXT NOT NULL DEFAULT '',
    market_or_plaza TEXT NOT NULL DEFAULT '',
    latitude REAL,
    longitude REAL,
    plan_tier TEXT NOT NULL DEFAULT 'FREE' CHECK (plan_tier IN ('FREE', 'PAID', 'PREMIUM')),
    seller_logo_url TEXT NOT NULL DEFAULT '',
    name TEXT NOT NULL,
    category TEXT NOT NULL DEFAULT 'General Building Materials',
    brand_or_spec TEXT NOT NULL DEFAULT '',
    sku_code TEXT NOT NULL DEFAULT '',
    description TEXT NOT NULL DEFAULT '',
    unit_label TEXT NOT NULL DEFAULT 'piece',
    price_ngn REAL NOT NULL DEFAULT 0,
    stock_quantity INTEGER NOT NULL DEFAULT 0,
    is_available INTEGER NOT NULL DEFAULT 1,
    is_negotiable INTEGER NOT NULL DEFAULT 0,
    min_order_quantity INTEGER NOT NULL DEFAULT 1,
    image_url TEXT NOT NULL DEFAULT '',
    created_at TEXT NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%SZ', 'now')),
    updated_at TEXT NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%SZ', 'now'))
);

CREATE INDEX IF NOT EXISTS idx_turso_products_seller ON seller_products (seller_user_id);
CREATE INDEX IF NOT EXISTS idx_turso_products_location ON seller_products (lower(state), lower(lga));
CREATE INDEX IF NOT EXISTS idx_turso_products_category ON seller_products (lower(category), is_available);
CREATE INDEX IF NOT EXISTS idx_turso_products_tier ON seller_products (plan_tier, updated_at DESC);

-- 2. Directory Ratings & Reviews (Strictly 1 rating per user/device; NO instant reply flow)
CREATE TABLE IF NOT EXISTS directory_ratings (
    id TEXT PRIMARY KEY,
    target_type TEXT NOT NULL CHECK (target_type IN ('PROVIDER', 'SELLER', 'PRODUCT')),
    target_id TEXT NOT NULL,
    target_label TEXT NOT NULL DEFAULT '',
    rater_device_id TEXT NOT NULL,
    rater_user_id TEXT,
    rater_name TEXT NOT NULL,
    rater_role TEXT NOT NULL DEFAULT 'GUEST',
    rating INTEGER NOT NULL CHECK (rating >= 1 AND rating <= 5),
    comment TEXT NOT NULL DEFAULT '',
    created_at TEXT NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%SZ', 'now')),
    updated_at TEXT NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%SZ', 'now'))
);

CREATE UNIQUE INDEX IF NOT EXISTS idx_turso_ratings_unique_device
    ON directory_ratings (target_type, target_id, rater_device_id);

CREATE UNIQUE INDEX IF NOT EXISTS idx_turso_ratings_unique_user
    ON directory_ratings (target_type, target_id, rater_user_id)
    WHERE rater_user_id IS NOT NULL AND rater_user_id != '';

CREATE INDEX IF NOT EXISTS idx_turso_ratings_target
    ON directory_ratings (target_type, target_id, updated_at DESC);

-- 3. Material Price Change Events (feeds Pro Price-Change Alerts)
CREATE TABLE IF NOT EXISTS material_price_change_events (
    id TEXT PRIMARY KEY,
    product_uid TEXT NOT NULL,
    seller_user_id TEXT NOT NULL,
    seller_business_name TEXT NOT NULL DEFAULT '',
    product_name TEXT NOT NULL,
    category TEXT NOT NULL DEFAULT 'General Building Materials',
    state TEXT NOT NULL DEFAULT '',
    lga TEXT NOT NULL DEFAULT '',
    old_price_ngn REAL NOT NULL DEFAULT 0,
    new_price_ngn REAL NOT NULL DEFAULT 0,
    unit_label TEXT NOT NULL DEFAULT 'piece',
    changed_at TEXT NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%SZ', 'now'))
);

CREATE INDEX IF NOT EXISTS idx_turso_price_changes_lookup
    ON material_price_change_events (lower(category), lower(state), changed_at DESC);
