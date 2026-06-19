-- Phase 10: custom API scopes, per-tenant SCIM tokens, login branding, home realm discovery

CREATE TABLE api_scopes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    scope_name VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_api_scopes_tenant_name UNIQUE (tenant_id, scope_name)
);

CREATE INDEX idx_api_scopes_tenant_id ON api_scopes(tenant_id);

CREATE TABLE scim_bearer_tokens (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    token_hash VARCHAR(64) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    last_used_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_scim_bearer_tokens_hash UNIQUE (token_hash)
);

CREATE INDEX idx_scim_bearer_tokens_tenant_id ON scim_bearer_tokens(tenant_id);

CREATE TABLE tenant_branding (
    tenant_id UUID PRIMARY KEY REFERENCES tenants(id) ON DELETE CASCADE,
    page_title VARCHAR(255),
    logo_url VARCHAR(2048),
    primary_color VARCHAR(7),
    background_color VARCHAR(7),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE identity_provider_email_domains (
    identity_provider_id UUID NOT NULL REFERENCES identity_providers(id) ON DELETE CASCADE,
    domain VARCHAR(255) NOT NULL,
    PRIMARY KEY (identity_provider_id, domain)
);

CREATE INDEX idx_idp_email_domains_domain ON identity_provider_email_domains(domain);

INSERT INTO permissions (id, name, resource, action, description, created_at, updated_at, version)
VALUES
    ('aaaaaaaa-aaaa-aaaa-aaaa-000000000010', 'scim-tokens:read', 'scim-tokens', 'read', 'View SCIM provisioning tokens', NOW(), NOW(), 0),
    ('aaaaaaaa-aaaa-aaaa-aaaa-000000000011', 'scim-tokens:write', 'scim-tokens', 'write', 'Manage SCIM provisioning tokens', NOW(), NOW(), 0),
    ('aaaaaaaa-aaaa-aaaa-aaaa-000000000012', 'api-scopes:read', 'api-scopes', 'read', 'View custom API scopes', NOW(), NOW(), 0),
    ('aaaaaaaa-aaaa-aaaa-aaaa-000000000013', 'api-scopes:write', 'api-scopes', 'write', 'Manage custom API scopes', NOW(), NOW(), 0),
    ('aaaaaaaa-aaaa-aaaa-aaaa-000000000014', 'branding:read', 'branding', 'read', 'View tenant login branding', NOW(), NOW(), 0),
    ('aaaaaaaa-aaaa-aaaa-aaaa-000000000015', 'branding:write', 'branding', 'write', 'Manage tenant login branding', NOW(), NOW(), 0)
ON CONFLICT (name) DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT 'bbbbbbbb-bbbb-bbbb-bbbb-000000000001', id FROM permissions
WHERE name IN (
    'scim-tokens:read', 'scim-tokens:write',
    'api-scopes:read', 'api-scopes:write',
    'branding:read', 'branding:write'
)
ON CONFLICT DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
VALUES
    ('bbbbbbbb-bbbb-bbbb-bbbb-000000000002', 'aaaaaaaa-aaaa-aaaa-aaaa-000000000010'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-000000000002', 'aaaaaaaa-aaaa-aaaa-aaaa-000000000011'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-000000000002', 'aaaaaaaa-aaaa-aaaa-aaaa-000000000012'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-000000000002', 'aaaaaaaa-aaaa-aaaa-aaaa-000000000013'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-000000000002', 'aaaaaaaa-aaaa-aaaa-aaaa-000000000014'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-000000000002', 'aaaaaaaa-aaaa-aaaa-aaaa-000000000015')
ON CONFLICT DO NOTHING;
