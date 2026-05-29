-- =============================================================================
-- Centimeter-X, DDL físico (espelha src/main/resources/db/migration/V1__init.sql)
-- Portável entre H2 (padrão) e PostgreSQL (perfil postgres).
-- Enums como VARCHAR; UUID e TIMESTAMP WITH TIME ZONE; timestamps em UTC.
-- O catálogo de estações IGS é carregado por V2__seed.sql.
-- =============================================================================

CREATE TABLE users (
    id            UUID PRIMARY KEY,
    name          VARCHAR(120) NOT NULL,
    email         VARCHAR(180) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    role          VARCHAR(20)  NOT NULL,
    active        BOOLEAN      NOT NULL,
    created_at    TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE UNIQUE INDEX uk_users_email ON users (email);

CREATE TABLE refresh_tokens (
    id         UUID PRIMARY KEY,
    user_id    UUID NOT NULL,
    token_hash VARCHAR(64) NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    revoked_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_refresh_token_user FOREIGN KEY (user_id) REFERENCES users (id)
);
CREATE INDEX idx_refresh_token_hash ON refresh_tokens (token_hash);
CREATE INDEX idx_refresh_token_user ON refresh_tokens (user_id);

CREATE TABLE base_stations (
    id                  UUID PRIMARY KEY,
    code                VARCHAR(16)  NOT NULL,
    name                VARCHAR(160) NOT NULL,
    latitude            DOUBLE PRECISION NOT NULL,
    longitude           DOUBLE PRECISION NOT NULL,
    online              BOOLEAN      NOT NULL,
    constellations      VARCHAR(200) NOT NULL,
    last_product_update TIMESTAMP WITH TIME ZONE
);
CREATE UNIQUE INDEX idx_base_station_code ON base_stations (code);
CREATE INDEX idx_base_station_coords ON base_stations (latitude, longitude);

CREATE TABLE rovers (
    id              UUID PRIMARY KEY,
    user_id         UUID NOT NULL,
    name            VARCHAR(120) NOT NULL,
    type            VARCHAR(30)  NOT NULL,
    status          VARCHAR(20)  NOT NULL,
    base_station_id UUID NOT NULL,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_rover_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_rover_base_station FOREIGN KEY (base_station_id) REFERENCES base_stations (id)
);
CREATE INDEX idx_rover_user ON rovers (user_id);
CREATE INDEX idx_rover_base_station ON rovers (base_station_id);

CREATE TABLE correction_sessions (
    id                     UUID PRIMARY KEY,
    rover_id               UUID NOT NULL,
    base_station_id        UUID NOT NULL,
    constellation          VARCHAR(60) NOT NULL,
    fix_status             VARCHAR(10) NOT NULL,
    horizontal_accuracy_cm DOUBLE PRECISION NOT NULL,
    vertical_accuracy_cm   DOUBLE PRECISION NOT NULL,
    satellites_used        INTEGER NOT NULL,
    correction_source      VARCHAR(20) NOT NULL,
    rover_latitude         DOUBLE PRECISION,
    rover_longitude        DOUBLE PRECISION,
    distance_km            DOUBLE PRECISION,
    geomagnetic_kp         DOUBLE PRECISION,
    space_weather_source   VARCHAR(30),
    risk_level             VARCHAR(10),
    started_at             TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_session_rover FOREIGN KEY (rover_id) REFERENCES rovers (id),
    CONSTRAINT fk_session_base_station FOREIGN KEY (base_station_id) REFERENCES base_stations (id)
);
CREATE INDEX idx_session_rover ON correction_sessions (rover_id);
CREATE INDEX idx_session_started_at ON correction_sessions (started_at);

CREATE TABLE occurrences (
    id                 UUID PRIMARY KEY,
    rover_id           UUID NOT NULL,
    type               VARCHAR(20) NOT NULL,
    description        VARCHAR(500),
    latitude           DOUBLE PRECISION NOT NULL,
    longitude          DOUBLE PRECISION NOT NULL,
    storage_ref        VARCHAR(300),
    photo_url          VARCHAR(300),
    photo_content_type VARCHAR(50),
    created_at         TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_occurrence_rover FOREIGN KEY (rover_id) REFERENCES rovers (id)
);
CREATE INDEX idx_occurrence_rover ON occurrences (rover_id);
CREATE INDEX idx_occurrence_created_at ON occurrences (created_at);

CREATE TABLE gnss_products (
    id              UUID PRIMARY KEY,
    base_station_id UUID NOT NULL,
    source          VARCHAR(20) NOT NULL,
    epoch           TIMESTAMP WITH TIME ZONE NOT NULL,
    storage_ref     VARCHAR(200) NOT NULL,
    ingested_at     TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_gnss_product_station FOREIGN KEY (base_station_id) REFERENCES base_stations (id)
);
CREATE INDEX idx_gnss_product_station ON gnss_products (base_station_id);
CREATE INDEX idx_gnss_product_epoch ON gnss_products (epoch);

CREATE TABLE audit_logs (
    id             UUID PRIMARY KEY,
    action         VARCHAR(60) NOT NULL,
    actor_id       UUID,
    resource_type  VARCHAR(40),
    resource_id    VARCHAR(80),
    detail         VARCHAR(500),
    correlation_id VARCHAR(40),
    ip             VARCHAR(60),
    created_at     TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_audit_created_at ON audit_logs (created_at);
CREATE INDEX idx_audit_actor ON audit_logs (actor_id);
