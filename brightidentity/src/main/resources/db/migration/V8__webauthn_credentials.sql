CREATE TABLE webauthn_credentials (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    credential_id VARCHAR(512) NOT NULL,
    attestation_object TEXT NOT NULL,
    client_data_json TEXT NOT NULL,
    transports VARCHAR(255),
    signature_count BIGINT NOT NULL DEFAULT 0,
    nickname VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    last_used_at TIMESTAMPTZ,
    CONSTRAINT uk_webauthn_credential_id UNIQUE (credential_id)
);

CREATE INDEX idx_webauthn_credentials_user ON webauthn_credentials(user_id);
