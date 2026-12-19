CREATE TABLE devices (
    id UUID PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    brand VARCHAR(120) NOT NULL,
    state VARCHAR(20) NOT NULL CHECK (state IN ('AVAILABLE', 'IN_USE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX idx_devices_brand ON devices (brand);
CREATE INDEX idx_devices_state ON devices (state);
