-- BrightIdentity V1: core IAM schema (enterprise multi-tenant foundation)

CREATE TABLE tenants (
    id              UUID PRIMARY KEY,
    name            VARCHAR(255) NOT NULL,
    slug            VARCHAR(100) NOT NULL,
    active          BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    version         BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT uk_tenants_slug UNIQUE (slug)
);

CREATE TABLE permissions (
    id              UUID PRIMARY KEY,
    name            VARCHAR(150) NOT NULL,
    resource        VARCHAR(100) NOT NULL,
    action          VARCHAR(50)  NOT NULL,
    description     VARCHAR(500),
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    version         BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT uk_permissions_name UNIQUE (name)
);

CREATE TABLE roles (
    id              UUID PRIMARY KEY,
    tenant_id       UUID         NOT NULL REFERENCES tenants (id),
    name            VARCHAR(100) NOT NULL,
    description     VARCHAR(500),
    system_role     BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    version         BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT uk_roles_tenant_name UNIQUE (tenant_id, name)
);

CREATE INDEX idx_roles_tenant_id ON roles (tenant_id);

CREATE TABLE users (
    id                      UUID PRIMARY KEY,
    tenant_id               UUID         NOT NULL REFERENCES tenants (id),
    email                   VARCHAR(320) NOT NULL,
    display_name            VARCHAR(255) NOT NULL,
    password_hash           VARCHAR(255),
    enabled                 BOOLEAN      NOT NULL DEFAULT TRUE,
    locked                  BOOLEAN      NOT NULL DEFAULT FALSE,
    email_verified          BOOLEAN      NOT NULL DEFAULT FALSE,
    failed_login_attempts   INT          NOT NULL DEFAULT 0,
    created_at              TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    version                 BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT uk_users_tenant_email UNIQUE (tenant_id, email)
);

CREATE INDEX idx_users_tenant_id ON users (tenant_id);
CREATE INDEX idx_users_email ON users (email);

CREATE TABLE user_roles (
    user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    role_id UUID NOT NULL REFERENCES roles (id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, role_id)
);

CREATE TABLE role_permissions (
    role_id       UUID NOT NULL REFERENCES roles (id) ON DELETE CASCADE,
    permission_id UUID NOT NULL REFERENCES permissions (id) ON DELETE CASCADE,
    PRIMARY KEY (role_id, permission_id)
);

CREATE TABLE client_applications (
    id                  UUID PRIMARY KEY,
    tenant_id           UUID REFERENCES tenants (id),
    client_id           VARCHAR(100) NOT NULL,
    client_secret_hash  VARCHAR(255),
    name                VARCHAR(255) NOT NULL,
    confidential        BOOLEAN      NOT NULL DEFAULT TRUE,
    enabled             BOOLEAN      NOT NULL DEFAULT TRUE,
    pkce_required       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    version             BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT uk_clients_client_id UNIQUE (client_id)
);

CREATE INDEX idx_clients_tenant_id ON client_applications (tenant_id);

CREATE TABLE client_redirect_uris (
    client_application_id UUID         NOT NULL REFERENCES client_applications (id) ON DELETE CASCADE,
    redirect_uri          VARCHAR(2048) NOT NULL
);

CREATE TABLE client_scopes (
    client_application_id UUID         NOT NULL REFERENCES client_applications (id) ON DELETE CASCADE,
    scope                 VARCHAR(100) NOT NULL
);

-- Default tenant for local development
INSERT INTO tenants (id, name, slug, active, created_at, updated_at, version)
VALUES ('00000000-0000-0000-0000-000000000001', 'Default Tenant', 'default', TRUE, NOW(), NOW(), 0);
