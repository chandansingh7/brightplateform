# BrightPlateform — Project Plan

> **Root placeholder**: `brightplateform`  
> **Location**: `/Users/chandan/MyDesktop/2026/projects/brightplateform`  
> **Ecosystem**: Pairs with [BrightStatus](https://github.com/) (`com.brightstatus`) as the first consuming app.

Use this document as the single source of truth when bootstrapping work in Cursor. Reference it with `@PLAN.md` in chat.

---

## Vision

Build a **self-hosted SSO + IAM platform** under the Bright product family. No third-party IdP dependency at the core — you own users, roles, tokens, and client registration.

| Module | Role | One-line purpose |
|--------|------|------------------|
| **BrightGate** | SSO gateway | Single entry point for login, redirects, session cookies, OAuth2/OIDC endpoints |
| **BrightIdentity** | IAM core | Users, groups, roles, permissions, org/tenant model, identity lifecycle |
| **BrightAuth** | Auth engine | Password/MFA, JWT issuance, refresh tokens, token introspection & revocation |
| **LumenID** | Client SDK & UI kit | Shared types, login widgets, token helpers for apps like BrightStatus |

**BrightStatus** remains a separate repo/app. It integrates with BrightPlateform as an OAuth2/OIDC **relying party** (resource server + OIDC client).

---

## Architecture (high level)

```
                    ┌─────────────────────────────────────┐
                    │           BrightGate                │
                    │  /authorize  /token  /userinfo      │
                    │  login UI proxy, session, CORS      │
                    └──────────────┬──────────────────────┘
                                   │
              ┌────────────────────┼────────────────────┐
              ▼                    ▼                    ▼
     ┌────────────────┐  ┌────────────────┐  ┌────────────────┐
     │  BrightAuth    │  │ BrightIdentity │  │    LumenID     │
     │  tokens, MFA   │  │  users, RBAC     │  │  SDK + UI lib  │
     └────────┬───────┘  └────────┬───────┘  └────────┬───────┘
              │                   │                    │
              └───────────────────┴────────────────────┘
                                  │
                          ┌───────▼────────┐
                          │  PostgreSQL    │
                          └────────────────┘

     External apps (e.g. BrightStatus) ──► BrightGate (OIDC client)
```

---

## Monorepo directory structure

```text
brightplateform/                     # ROOT — Gradle multi-project (Groovy DSL)
├── PLAN.md                          # This file
├── README.md                        # Quick start (create when scaffolding)
├── .gitignore
├── settings.gradle                  # include all subprojects
├── build.gradle                     # shared plugins, dependency versions
├── gradle.properties
├── gradlew
├── gradlew.bat
├── gradle/wrapper/
│
├── docker-compose.yml               # postgres (+ redis later for sessions)
│
├── docs/
│   ├── architecture.md
│   ├── api-spec.yaml                # OpenAPI — BrightGate public API
│   ├── oidc-discovery.md            # /.well-known/openid-configuration
│   ├── threat-model.md
│   └── integration-brightstatus.md  # How BrightStatus registers as a client
│
├── brightgate/                      # SUBPROJECT — SSO gateway (deployable)
│   ├── build.gradle
│   └── src/
│       ├── main/java/com/brightsso/gate/
│       │   ├── BrightGateApplication.java
│       │   ├── config/
│       │   ├── controller/          # OAuth2/OIDC endpoints
│       │   ├── filter/
│       │   └── service/
│       ├── main/resources/
│       │   └── application.yml
│       └── test/java/com/brightsso/gate/
│
├── brightidentity/                  # SUBPROJECT — IAM domain & APIs
│   ├── build.gradle
│   └── src/
│       ├── main/java/com/brightsso/identity/
│       │   ├── domain/              # User, Role, Permission, Tenant
│       │   ├── repository/
│       │   ├── service/
│       │   └── api/
│       ├── main/resources/
│       │   └── db/migration/        # Flyway: V1__users.sql, etc.
│       └── test/java/com/brightsso/identity/
│
├── brightauth/                      # SUBPROJECT — Auth engine (library + optional service)
│   ├── build.gradle
│   └── src/
│       ├── main/java/com/brightsso/auth/
│       │   ├── jwt/                 # issue, validate, refresh
│       │   ├── password/            # bcrypt/argon2 — NO hardcoded secrets
│       │   ├── mfa/                 # TOTP hooks (phase 4)
│       │   └── token/               # revocation, introspection
│       └── test/java/com/brightsso/auth/
│
├── lumenid/                         # SUBPROJECT — Client SDK (Java first; TS later)
│   ├── build.gradle
│   └── src/
│       ├── main/java/com/brightsso/lumenid/
│       │   ├── OidcClient.java
│       │   ├── TokenStore.java
│       │   └── BrightPlateformConfig.java
│       └── test/java/com/brightsso/lumenid/
│
├── lumenid-ui/                      # OPTIONAL — React login/admin components (phase 3)
│   ├── package.json
│   └── src/
│       ├── components/
│       └── pages/
│
└── infra/
    ├── k8s/
    └── terraform/
```

### Gradle `settings.gradle` (target)

```groovy
rootProject.name = 'brightplateform'

include 'brightgate'
include 'brightidentity'
include 'brightauth'
include 'lumenid'
```

---

## Module responsibilities (detail)

### BrightGate
- Public-facing **OAuth2.1 / OpenID Connect** provider surface
- Endpoints: `/oauth2/authorize`, `/oauth2/token`, `/oauth2/revoke`, `/userinfo`, `/.well-known/openid-configuration`
- Session management (cookie or server-side session store)
- Rate limiting, CORS, redirect URI validation
- Depends on: `brightauth`, `brightidentity`

### BrightIdentity
- **IAM data model**: User, Role, Permission, Group, ClientApplication, Tenant
- Admin APIs: CRUD users, assign roles, register OIDC clients
- Password policies, account lockout, audit log
- Flyway migrations; JPA repositories
- Depends on: nothing (core domain); consumed by BrightGate & BrightAuth

### BrightAuth
- Credential verification (delegate user lookup to BrightIdentity)
- **JWT** access tokens + refresh tokens (signing key from env: `BRIGHTPLATEFORM_JWT_SECRET` or JWKS)
- PKCE support for authorization code flow
- Token introspection & revocation list
- Library module; BrightGate embeds or calls it in-process initially

### LumenID
- **Developer-facing SDK** for consuming apps
- Java library first (BrightStatus is Java): OIDC login URL builder, token exchange, JWT validation helpers
- Future: `@brightsso/lumenid` npm package for web frontends
- No secrets in code — config via env / `application.yml`

---

## Tech stack (aligned with BrightStatus)

| Layer | Choice | Notes |
|-------|--------|-------|
| Language | Java 17+ | Match BrightStatus toolchain |
| Build | Gradle (Groovy DSL) | Multi-project |
| Group ID | `com.brightsso` | BrightStatus uses `com.brightstatus` |
| API framework | Spring Boot 3.x | BrightGate deployable; others can be libraries |
| Database | PostgreSQL 16 | Via docker-compose locally |
| Migrations | Flyway | Under `brightidentity` |
| Tests | JUnit 5 + Mockito | Required for every new service class |
| Secrets | Environment variables | Never commit passwords or JWT secrets |

---

## Implementation phases

### Phase 0 — Scaffold (start here)
- [x] Init Gradle multi-project at `brightplateform/`
- [x] Add `settings.gradle`, root `build.gradle`, wrapper
- [ ] Create empty subproject dirs: `brightgate`, `brightidentity`, `brightauth`, `lumenid`
- [ ] Add `docker-compose.yml` with Postgres
- [ ] Add `.gitignore` (`.gradle/`, `build/`, `.env`, `*.pem`)

### Phase 1 — BrightIdentity foundation
- [ ] Entities: `User`, `Role`, `Permission`, `ClientApplication`
- [ ] Flyway `V1__schema.sql`
- [ ] `UserService`, `RoleService` + unit tests
- [ ] REST: `POST /internal/users`, `GET /internal/users/{id}` (internal only initially)

### Phase 2 — BrightAuth
- [ ] Password hashing (BCrypt or Argon2)
- [ ] `JwtService`: issue, parse, validate expiry
- [ ] `RefreshTokenService` + persistence
- [ ] Unit tests for JWT round-trip and invalid token cases

### Phase 3 — BrightGate (OIDC MVP)
- [ ] Spring Security OAuth2 Authorization Server (or custom minimal OIDC)
- [ ] Authorization code + PKCE flow
- [ ] Discovery document at `/.well-known/openid-configuration`
- [ ] Register test client: `brightstatus-local`
- [ ] Integration test: full code → token exchange

### Phase 4 — LumenID + BrightStatus integration
- [ ] `OidcClient` in LumenID with tests
- [ ] Doc: `docs/integration-brightstatus.md`
- [ ] BrightStatus: add OIDC client config, protect routes with JWT

### Phase 5 — Hardening
- [x] MFA (TOTP)
- [x] Admin UI (`lumenid-ui` or BrightGate embedded templates)
- [x] Audit logging, rate limits
- [x] `docs/threat-model.md`

### Phase 6 — Developer Portal
- [x] OIDC client registration UI (`/portal`)
- [x] User management (create, password, MFA)
- [x] Audit log viewer
- [x] OAuth consent screen
- [x] Internal client REST API

### Phase 7 — Token & Cryptography ✅
- [x] RS256 JWT signing + `/.well-known/jwks.json`
- [x] HS256 backward compatibility
- [x] `POST /oauth2/introspect`
- [x] `client_credentials` grant (M2M)
- [x] `private_key_jwt` client auth
- [x] LumenID JWKS validator (`validateWithJwks`)
- [ ] mTLS client authentication (ingress / gateway level) — see `docs/mtls-gateway.md`
- [ ] See `docs/enterprise-roadmap.md`

### Phase 8 — Enterprise Authentication ✅
- [x] Password reset flow (`/login/forgot`, `/login/reset`)
- [x] Email verification (`/login/verify-email`)
- [x] Email service (SMTP or dev console logging)
- [x] WebAuthn / passkeys (login + portal enrollment)
- [x] SAML 2.0 SP (`/saml2/authenticate/{id}`, DB-backed `RelyingPartyRegistration`)
- [x] LDAP / AD connector (password login fallback via enabled LDAP IdPs)
- [x] Social / enterprise OIDC brokers (`/login/external/{id}`)
- [x] SMS / email OTP MFA (portal enrollment + login resend)
- [x] Portal identity provider CRUD (`/portal/identity-providers`)

### Phase 9 — Enterprise Admin & Tenancy ✅
- [x] Portal admin accounts (email/password login, bootstrap runner)
- [x] RBAC for portal (admin / developer / auditor roles + permission checks)
- [x] Multi-tenant selector + tenant CRUD (platform admins)
- [x] Session management UI (list/revoke OAuth refresh tokens)
- [x] Roles in JWT access/id tokens
- [x] SCIM provisioning (Users/Groups CRUD, `/Schemas`, `/ResourceTypes`, Entra-style filters)
- [x] Groups (SCIM + portal)
- [x] OIDC parity: scope in tokens, scope-gated UserInfo, refresh scope, optional PKCE, tenant enforcement
- [x] Tenant-aware login (IdPs resolved from OAuth `client_id`)
- [x] RP-initiated logout (`end_session_endpoint`)

### Phase 10 — Production & Frontends (in progress)
- [x] Per-tenant SCIM bearer tokens (portal)
- [x] Custom API scopes (tenant-defined, portal)
- [x] Branded Universal Login themes (tenant branding on `/login`)
- [x] Home realm discovery (email domain → IdP)
- [x] `lumenid-ui` React library (scaffold + LoginForm)
- [ ] Redis sessions + distributed rate limits
- [ ] BrightGate Console SPA
- [ ] K8s / observability

---

## Configuration & secrets

Create `.env.example` (never commit `.env`):

```bash
# Database
BRIGHTPLATEFORM_DB_URL=jdbc:postgresql://localhost:5432/brightplateform
BRIGHTPLATEFORM_DB_USER=brightplateform
BRIGHTPLATEFORM_DB_PASSWORD=          # set locally or via env

# JWT — HS256 (dev) or RS256 (production)
BRIGHTPLATEFORM_JWT_SECRET=          # required for HS256
BRIGHTPLATEFORM_JWT_SIGNING_ALGORITHM=HS256
BRIGHTPLATEFORM_JWT_PRIVATE_KEY=     # PEM for RS256 — ./script/generate-jwt-keys.sh
BRIGHTPLATEFORM_JWT_PUBLIC_KEY=      # PEM (optional)
BRIGHTPLATEFORM_JWT_KEY_ID=brightgate-1

# BrightGate
BRIGHT_GATE_PORT=8080
BRIGHT_GATE_ISSUER=http://localhost:8080
```

---

## Package naming

| Module | Base package |
|--------|----------------|
| brightgate | `com.brightsso.gate` |
| brightidentity | `com.brightsso.identity` |
| brightauth | `com.brightsso.auth` |
| lumenid | `com.brightsso.lumenid` |

BrightStatus (separate repo) stays `com.brightstatus` and depends on LumenID via Gradle:

```kotlin
dependencies {
    implementation(project(":lumenid"))  // or maven coordinate once published
}
```

---

## Cursor workflow

1. Open folder: `/Users/chandan/MyDesktop/2026/projects/brightplateform`
2. In chat: `@PLAN.md implement Phase 0 scaffold`
3. Then: `@PLAN.md implement Phase 1 BrightIdentity entities and Flyway migration`
4. Keep BrightStatus open in a second window for Phase 4 integration

### Suggested first prompts

```
@PLAN.md Create Gradle multi-project scaffold with brightgate, brightidentity, brightauth, lumenid subprojects. Java 17, Spring Boot 3.4. Match structure in PLAN.md Phase 0.
```

```
@PLAN.md Implement Phase 1: User, Role, Permission entities in brightidentity with Flyway V1 migration and UserService tests.
```

---

## Naming reference

| Name | Use in repo | Display name |
|------|-------------|--------------|
| brightplateform | Root Gradle project | BrightPlateform |
| brightgate | `brightgate/` | BrightGate |
| brightidentity | `brightidentity/` | BrightIdentity |
| brightauth | `brightauth/` | BrightAuth |
| lumenid | `lumenid/` | LumenID |
| — | External | BrightStatus (consumer) |

---

## Open decisions (resolve before Phase 3)

- [ ] **Deploy model**: single JAR (BrightGate embeds all modules) vs split microservices
- [ ] **Session store**: in-memory dev → Redis prod
- [ ] **UI**: server-side Thymeleaf in BrightGate vs separate `lumenid-ui` React app
- [ ] **SAML**: needed later? (if yes, plan BrightGate SAML module)

---

*Last updated: 2026-06-18 — Phases 6–10 documented in `docs/enterprise-roadmap.md`*
