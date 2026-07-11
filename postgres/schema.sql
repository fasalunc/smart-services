-- =========================================================
-- Postgres schema (owned by the container init, runs ONCE on a
-- fresh volume). Hibernate uses ddl-auto=none against this.
-- Keep this in sync with the JPA entities.
-- Idempotent: CREATE TABLE IF NOT EXISTS / ON CONFLICT DO NOTHING.
-- =========================================================

CREATE EXTENSION IF NOT EXISTS pg_trgm;

CREATE TABLE IF NOT EXISTS app_user (
    id BIGSERIAL PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(50) NOT NULL,
    created_at TIMESTAMP
);

CREATE TABLE IF NOT EXISTS service_type (
    id BIGSERIAL PRIMARY KEY,
    type VARCHAR(50) NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS professional (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255),
    service_type VARCHAR(255),
    location VARCHAR(255),
    lat DOUBLE PRECISION,
    lng DOUBLE PRECISION,
    available BOOLEAN,
    phone VARCHAR(255),
    rating_average DOUBLE PRECISION DEFAULT 0.0,
    rating_count INT DEFAULT 0,
    app_user_id BIGINT
);

CREATE TABLE IF NOT EXISTS booking (
    id BIGSERIAL PRIMARY KEY,
    customer_id BIGINT NOT NULL,
    professional_id BIGINT NOT NULL,
    service_type VARCHAR(255),
    lat DOUBLE PRECISION,
    lng DOUBLE PRECISION,
    location_name VARCHAR(255),
    status VARCHAR(50),
    note VARCHAR(1000),
    created_at TIMESTAMP
);

CREATE TABLE IF NOT EXISTS rating (
    id BIGSERIAL PRIMARY KEY,
    booking_id BIGINT,
    professional_id BIGINT NOT NULL,
    customer_id BIGINT NOT NULL,
    stars INT,
    comment VARCHAR(1000),
    created_at TIMESTAMP
);
