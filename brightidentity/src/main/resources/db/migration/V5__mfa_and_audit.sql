-- Phase 5: MFA enrollment and security audit log

CREATE TABLE user_mfa (
    id                  UUID PRIMARY KEY,
    user_id             UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    encrypted_secret    VARCHAR(512) NOT NULL,
    enabled             BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    version             BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT uk_user_mfa_user_id UNIQUE (user_id)
);

CREATE TABLE audit_logs (
    id              UUID PRIMARY KEY,
    tenant_id       UUID REFERENCES tenants (id),
    actor_user_id   UUID REFERENCES users (id),
    action          VARCHAR(100) NOT NULL,
    resource_type   VARCHAR(100),
    resource_id     VARCHAR(255),
    ip_address      VARCHAR(45),
    user_agent      VARCHAR(500),
    details         VARCHAR(2000),
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_audit_logs_created_at ON audit_logs (created_at DESC);
CREATE INDEX idx_audit_logs_action ON audit_logs (action);
CREATE INDEX idx_audit_logs_tenant_id ON audit_logs (tenant_id);
