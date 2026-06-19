# BrightPlateform Enterprise Roadmap

Phases 0–5 delivered the OIDC MVP, LumenID SDK, hardening (MFA, audit, rate limits), and the developer portal.

Phases 6–10 take BrightPlateform from **MVP → enterprise self-hosted IAM**.

---

## Phase 6 — Developer Portal ✅

**Goal:** Self-service OIDC app registration and tenant admin.

| Deliverable | Status |
|-------------|--------|
| Developer portal UI (`/portal`) | ✅ |
| OIDC client registration (public + confidential) | ✅ |
| User password / MFA enrollment | ✅ |
| Audit log viewer | ✅ |
| OAuth consent screen | ✅ |
| Internal client REST API | ✅ |

---

## Phase 7 — Token & Cryptography ✅

**Goal:** Production-grade tokens; machine-to-machine auth; no shared JWT secrets.

| Deliverable | Status |
|-------------|--------|
| RS256 JWT signing + `/.well-known/jwks.json` | ✅ |
| HS256 backward compatibility (dev / migration) | ✅ |
| `POST /oauth2/introspect` (RFC 7662) | ✅ |
| `client_credentials` grant (M2M) | ✅ |
| Discovery doc: `jwks_uri`, `introspection_endpoint` | ✅ |
| `private_key_jwt` client auth | ✅ |
| LumenID JWKS validator | ✅ |
| mTLS client authentication | ✅ (documented — `docs/mtls-gateway.md`) |

**Env vars:**

```bash
# Default: HS256 (existing)
BRIGHTPLATEFORM_JWT_SECRET=...

# Production: RS256
BRIGHTPLATEFORM_JWT_SIGNING_ALGORITHM=RS256
BRIGHTPLATEFORM_JWT_PRIVATE_KEY=   # PEM — ./script/generate-jwt-keys.sh
BRIGHTPLATEFORM_JWT_PUBLIC_KEY=    # PEM (optional; derived from private)
BRIGHTPLATEFORM_JWT_KEY_ID=brightgate-1
```

---

## Phase 8 — Enterprise Authentication Methods ✅

**Goal:** Match Okta/Keycloak login breadth.

| Deliverable | Status |
|-------------|--------|
| Password reset + email verification | ✅ |
| Email service (SMTP / dev logging) | ✅ |
| WebAuthn / passkeys | ✅ |
| Portal: client public key for `private_key_jwt` | ✅ |
| SAML 2.0 SP (consume external IdP) | ✅ |
| LDAP / Active Directory | ✅ |
| Social OIDC brokers (Google, Azure AD, GitHub) | ✅ |
| SMS / email OTP MFA | ✅ |
| Portal identity provider CRUD | ✅ |

---

## Phase 9 — Enterprise Admin & Multi-Tenancy ✅

**Goal:** Real admin model; tenant isolation; provisioning; OIDC enterprise parity.

| Deliverable | Status |
|-------------|--------|
| Portal admin accounts | ✅ |
| RBAC (admin / developer / auditor) | ✅ |
| Multi-tenant selector + isolation | ✅ |
| Session management (list / revoke) | ✅ |
| Role assignment UI + claims in tokens | ✅ |
| SCIM 2.0 provisioning | ✅ |
| Groups | ✅ |
| Scope in access/refresh tokens + scope-gated UserInfo | ✅ |
| Tenant enforcement at authorize + tenant-aware login | ✅ |
| RP-initiated logout (`end_session_endpoint`) | ✅ |
| SCIM `/Schemas`, `/ResourceTypes`, Entra-style filters | ✅ |

---

## Phase 10 — Production Platform & Frontends

**Goal:** HA deployment; modern UI; SDK ecosystem.

| Deliverable | Priority |
|-------------|----------|
| Redis session store + distributed rate limiting | High |
| `lumenid-ui` React component library | High |
| BrightGate Console SPA (replace Thymeleaf portal) | High |
| Branded Universal Login themes | Medium |
| K8s manifests + observability | Medium |
| TypeScript / npm `@brightsso/lumenid` | Medium |

---

## Comparison targets

| Capability | Phase 5 | Phase 7 | Phase 10 |
|------------|---------|---------|----------|
| OIDC auth code + PKCE | ✅ | ✅ | ✅ |
| Developer portal | ✅ | ✅ | ✅ (React) |
| JWKS / RS256 | ❌ | ✅ | ✅ |
| M2M (`client_credentials`) | ❌ | ✅ | ✅ |
| Token introspection | ❌ | ✅ | ✅ |
| WebAuthn / SAML / LDAP | ❌ | ❌ | ✅ |
| Enterprise admin RBAC | ❌ | ❌ | ✅ |
| Production HA | ❌ | ❌ | ✅ |

---

## Recommended implementation order

1. ~~**Phase 7** — crypto + M2M~~ ✅
2. ~~**Phase 8** — federation + OTP MFA~~ ✅
3. ~~**Phase 9** — portal RBAC + multi-tenant + SCIM + OIDC parity~~ ✅
4. **Phase 10 (partial)** — Redis sessions + distributed rate limits
5. **Phase 10 (UI)** — React console + login themes

See also [mtls-gateway.md](./mtls-gateway.md), [threat-model.md](./threat-model.md) and [enterprise-roadmap.md](./enterprise-roadmap.md).
