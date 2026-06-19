-- Portal RBAC: permissions, system roles, and role-permission mappings for default tenant

INSERT INTO permissions (id, name, resource, action, description, created_at, updated_at, version)
VALUES
    ('aaaaaaaa-aaaa-aaaa-aaaa-000000000001', 'portal:access', 'portal', 'access', 'Access developer portal', NOW(), NOW(), 0),
    ('aaaaaaaa-aaaa-aaaa-aaaa-000000000002', 'applications:read', 'applications', 'read', 'View OIDC applications', NOW(), NOW(), 0),
    ('aaaaaaaa-aaaa-aaaa-aaaa-000000000003', 'applications:write', 'applications', 'write', 'Manage OIDC applications', NOW(), NOW(), 0),
    ('aaaaaaaa-aaaa-aaaa-aaaa-000000000004', 'users:read', 'users', 'read', 'View users', NOW(), NOW(), 0),
    ('aaaaaaaa-aaaa-aaaa-aaaa-000000000005', 'users:write', 'users', 'write', 'Manage users and credentials', NOW(), NOW(), 0),
    ('aaaaaaaa-aaaa-aaaa-aaaa-000000000006', 'roles:write', 'roles', 'write', 'Assign portal roles', NOW(), NOW(), 0),
    ('aaaaaaaa-aaaa-aaaa-aaaa-000000000007', 'audit:read', 'audit', 'read', 'View audit log', NOW(), NOW(), 0),
    ('aaaaaaaa-aaaa-aaaa-aaaa-000000000008', 'identity-providers:read', 'identity-providers', 'read', 'View identity providers', NOW(), NOW(), 0),
    ('aaaaaaaa-aaaa-aaaa-aaaa-000000000009', 'identity-providers:write', 'identity-providers', 'write', 'Manage identity providers', NOW(), NOW(), 0),
    ('aaaaaaaa-aaaa-aaaa-aaaa-00000000000a', 'tenants:read', 'tenants', 'read', 'View tenants', NOW(), NOW(), 0),
    ('aaaaaaaa-aaaa-aaaa-aaaa-00000000000b', 'tenants:write', 'tenants', 'write', 'Create and manage tenants', NOW(), NOW(), 0),
    ('aaaaaaaa-aaaa-aaaa-aaaa-00000000000c', 'sessions:read', 'sessions', 'read', 'View active OAuth sessions', NOW(), NOW(), 0),
    ('aaaaaaaa-aaaa-aaaa-aaaa-00000000000d', 'sessions:write', 'sessions', 'write', 'Revoke OAuth sessions', NOW(), NOW(), 0)
ON CONFLICT (name) DO NOTHING;

INSERT INTO roles (id, tenant_id, name, description, system_role, created_at, updated_at, version)
VALUES
    ('bbbbbbbb-bbbb-bbbb-bbbb-000000000001', '00000000-0000-0000-0000-000000000001', 'admin', 'Full portal access', TRUE, NOW(), NOW(), 0),
    ('bbbbbbbb-bbbb-bbbb-bbbb-000000000002', '00000000-0000-0000-0000-000000000001', 'developer', 'Manage apps and users', TRUE, NOW(), NOW(), 0),
    ('bbbbbbbb-bbbb-bbbb-bbbb-000000000003', '00000000-0000-0000-0000-000000000001', 'auditor', 'Read-only portal access', TRUE, NOW(), NOW(), 0)
ON CONFLICT (tenant_id, name) DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT 'bbbbbbbb-bbbb-bbbb-bbbb-000000000001', id FROM permissions
ON CONFLICT DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
VALUES
    ('bbbbbbbb-bbbb-bbbb-bbbb-000000000002', 'aaaaaaaa-aaaa-aaaa-aaaa-000000000001'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-000000000002', 'aaaaaaaa-aaaa-aaaa-aaaa-000000000002'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-000000000002', 'aaaaaaaa-aaaa-aaaa-aaaa-000000000003'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-000000000002', 'aaaaaaaa-aaaa-aaaa-aaaa-000000000004'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-000000000002', 'aaaaaaaa-aaaa-aaaa-aaaa-000000000005'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-000000000002', 'aaaaaaaa-aaaa-aaaa-aaaa-000000000008'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-000000000002', 'aaaaaaaa-aaaa-aaaa-aaaa-000000000009')
ON CONFLICT DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
VALUES
    ('bbbbbbbb-bbbb-bbbb-bbbb-000000000003', 'aaaaaaaa-aaaa-aaaa-aaaa-000000000001'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-000000000003', 'aaaaaaaa-aaaa-aaaa-aaaa-000000000002'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-000000000003', 'aaaaaaaa-aaaa-aaaa-aaaa-000000000004'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-000000000003', 'aaaaaaaa-aaaa-aaaa-aaaa-000000000007'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-000000000003', 'aaaaaaaa-aaaa-aaaa-aaaa-00000000000c')
ON CONFLICT DO NOTHING;
