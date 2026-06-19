CREATE TABLE groups (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_groups_tenant_name UNIQUE (tenant_id, name)
);

CREATE INDEX idx_groups_tenant_id ON groups(tenant_id);

CREATE TABLE user_groups (
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    group_id UUID NOT NULL REFERENCES groups(id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, group_id)
);

CREATE INDEX idx_user_groups_group ON user_groups(group_id);

ALTER TABLE users ADD COLUMN IF NOT EXISTS external_id VARCHAR(255);
CREATE INDEX idx_users_external_id ON users(tenant_id, external_id);

INSERT INTO permissions (id, name, resource, action, description, created_at, updated_at, version)
VALUES
    ('aaaaaaaa-aaaa-aaaa-aaaa-00000000000e', 'groups:read', 'groups', 'read', 'View groups', NOW(), NOW(), 0),
    ('aaaaaaaa-aaaa-aaaa-aaaa-00000000000f', 'groups:write', 'groups', 'write', 'Manage groups', NOW(), NOW(), 0)
ON CONFLICT (name) DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
VALUES
    ('bbbbbbbb-bbbb-bbbb-bbbb-000000000001', 'aaaaaaaa-aaaa-aaaa-aaaa-00000000000e'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-000000000001', 'aaaaaaaa-aaaa-aaaa-aaaa-00000000000f'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-000000000002', 'aaaaaaaa-aaaa-aaaa-aaaa-00000000000e'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-000000000002', 'aaaaaaaa-aaaa-aaaa-aaaa-00000000000f'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-000000000003', 'aaaaaaaa-aaaa-aaaa-aaaa-00000000000e')
ON CONFLICT DO NOTHING;
