-- ═══════════════════════════════════════════
-- Subscription Management System – Schema
-- PostgreSQL 14+
-- ═══════════════════════════════════════════

CREATE DATABASE subscription_db;
\c subscription_db;

-- Plans
CREATE TABLE IF NOT EXISTS subscription_plans (
    id            BIGSERIAL PRIMARY KEY,
    name          VARCHAR(100) NOT NULL UNIQUE,
    purchase_cost NUMERIC(10,2) NOT NULL,
    duration_days INTEGER      NOT NULL,
    description   VARCHAR(500),
    active        BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- Subscribers
CREATE TABLE IF NOT EXISTS subscribers (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(100) NOT NULL,
    phone_number    VARCHAR(15)  NOT NULL,
    email           VARCHAR(150),
    gender          VARCHAR(10)  NOT NULL CHECK (gender IN ('MALE','FEMALE','OTHER')),
    plan_id         BIGINT       NOT NULL REFERENCES subscription_plans(id),
    enrollment_date DATE         NOT NULL,
    expiry_date     DATE         NOT NULL,
    status          VARCHAR(15)  NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE','EXPIRED','INACTIVE')),
    amount_paid     NUMERIC(10,2) NOT NULL,
    extension_days  INTEGER      NOT NULL DEFAULT 0,
    notes           VARCHAR(500),
    created_at      TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- Indexes for reports and lookups
CREATE INDEX IF NOT EXISTS idx_phone_number    ON subscribers(phone_number);
CREATE INDEX IF NOT EXISTS idx_enrollment_date ON subscribers(enrollment_date);
CREATE INDEX IF NOT EXISTS idx_expiry_date     ON subscribers(expiry_date);
CREATE INDEX IF NOT EXISTS idx_status          ON subscribers(status);
CREATE INDEX IF NOT EXISTS idx_status_expiry   ON subscribers(status, expiry_date);

-- Sample plans
INSERT INTO subscription_plans (name, purchase_cost, duration_days, description) VALUES
    ('Monthly Basic',   999.00,  30,  '1 month standard subscription'),
    ('Quarterly',      2699.00,  90,  '3 months – save 10%'),
    ('Half Yearly',    4999.00, 180,  '6 months – best value'),
    ('Annual',         8999.00, 365,  '1 year – maximum savings')
ON CONFLICT (name) DO NOTHING;
