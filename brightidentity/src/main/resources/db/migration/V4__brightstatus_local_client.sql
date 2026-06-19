-- Seed local OIDC client for BrightStatus development

INSERT INTO client_applications (
    id,
    tenant_id,
    client_id,
    client_secret_hash,
    name,
    confidential,
    enabled,
    pkce_required,
    created_at,
    updated_at,
    version
) VALUES (
    '00000000-0000-0000-0000-000000000010',
    '00000000-0000-0000-0000-000000000001',
    'brightstatus-local',
    NULL,
    'BrightStatus (local dev)',
    FALSE,
    TRUE,
    TRUE,
    NOW(),
    NOW(),
    0
);

INSERT INTO client_redirect_uris (client_application_id, redirect_uri) VALUES
    ('00000000-0000-0000-0000-000000000010', 'http://localhost:8081/login/oauth2/code/brightstatus'),
    ('00000000-0000-0000-0000-000000000010', 'http://127.0.0.1:8081/login/oauth2/code/brightstatus');

INSERT INTO client_scopes (client_application_id, scope) VALUES
    ('00000000-0000-0000-0000-000000000010', 'openid'),
    ('00000000-0000-0000-0000-000000000010', 'profile');
