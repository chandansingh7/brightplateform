-- BrightAuth: short-lived authorization codes for OAuth2 authorization code + PKCE flow

CREATE TABLE authorization_codes (
    id                      UUID PRIMARY KEY,
    code_hash               VARCHAR(64)  NOT NULL,
    user_id                 UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    client_id               VARCHAR(100) NOT NULL,
    redirect_uri            VARCHAR(2048) NOT NULL,
    scope                   VARCHAR(500) NOT NULL,
    code_challenge          VARCHAR(128) NOT NULL,
    code_challenge_method   VARCHAR(10)  NOT NULL DEFAULT 'S256',
    expires_at              TIMESTAMPTZ  NOT NULL,
    consumed                BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at              TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    version                 BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT uk_authorization_codes_code_hash UNIQUE (code_hash)
);

CREATE INDEX idx_authorization_codes_user_id ON authorization_codes (user_id);
CREATE INDEX idx_authorization_codes_expires_at ON authorization_codes (expires_at);
