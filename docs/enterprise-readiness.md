# Enterprise readiness

Target maturity for BrightPlateform as a self-hosted identity platform. Updated after enterprise hardening (OIDC parity, tenant-aware login, SCIM metadata, logout).

## Scenario ratings

| Scenario | Rating | Status |
|----------|--------|--------|
| Plug Bright apps into shared SSO | **9/10** | OIDC + PKCE + SSO session + onboarding doc |
| Plug any modern OIDC app | **8.5/10** | Scope in tokens, scope-gated UserInfo, optional PKCE for confidential clients, discovery + logout |
| Corporate login (Azure/Okta/AD) behind BrightGate | **8/10** | SAML SP + OIDC broker + LDAP; tenant resolved from OAuth `client_id` |
| Provision users from Entra/Okta (SCIM) | **8.5/10** | Per-tenant SCIM tokens in portal + global env fallback |
| Replace Okta/Auth0 for whole company | **6.5/10** | Custom API scopes, branded login, home realm discovery; SAML IdP outbound still pending |

## What was hardened

### OIDC / SSO

- **`scope` claim** on user access tokens; preserved on refresh (stored on refresh token)
- **UserInfo** returns `email` / `name` only when those scopes were granted
- **Optional PKCE** for confidential clients (`pkce_required=false`)
- **Tenant enforcement** — user tenant must match OAuth client tenant at authorize
- **RP-initiated logout** — `GET /oauth2/logout?post_logout_redirect_uri=...` (in discovery as `end_session_endpoint`)
- **Tenant-aware login** — `/login` loads IdPs for the tenant inferred from pending OAuth `client_id`

### SCIM (Entra / Okta)

- `GET /scim/v2/Schemas`
- `GET /scim/v2/ResourceTypes`
- User filters: `userName eq`, `externalId eq`, `emails.value eq`
- Group filters: `displayName eq`
- **Per-tenant SCIM bearer tokens** — portal → SCIM tokens (hashed at rest; global env token still supported)

### Phase 10 (started)

- **Custom API scopes** — portal → API scopes (`orders:read`, assign to OIDC apps)
- **Tenant login branding** — portal → Login branding (title, logo, colors on `/login`)
- **Home realm discovery** — email domain → IdP hint on `/login` via `GET /login/idp-hint`
- **`lumenid-ui`** — React `LoginForm` scaffold for future Universal Login SPA

### Operations

- Production profile: Redis sessions, RS256/JWKS, K8s, runbooks, SIEM audit export
- See [production-deployment.md](./production-deployment.md), [sso-onboarding.md](./sso-onboarding.md)

## Enterprise deployment checklist

### 1. Platform (required)

- [ ] `SPRING_PROFILES_ACTIVE=production`
- [ ] `BRIGHTPLATEFORM_REDIS_ENABLED=true`
- [ ] `BRIGHTPLATEFORM_JWT_SIGNING_ALGORITHM=RS256` + `./script/generate-jwt-keys.sh`
- [ ] `BRIGHT_GATE_ISSUER=https://auth.yourcompany.com` (exact public URL)
- [ ] TLS at ingress; block `/internal/**` from public internet

### 2. Connect applications (OIDC)

- [ ] Register each app in portal with exact redirect URIs
- [ ] App uses issuer discovery: `/.well-known/openid-configuration`
- [ ] Scopes: `openid profile` (+ `email` if needed)
- [ ] Follow [sso-onboarding.md](./sso-onboarding.md)

### 3. Corporate identity (federation)

- [ ] Portal → **Identity Providers** → add Azure AD OIDC, SAML, or LDAP
- [ ] Test `/login` from an app OAuth flow (tenant IdPs load automatically)
- [ ] Enable MFA for privileged users

### 4. User provisioning (SCIM)

- [ ] Set `BRIGHTPLATEFORM_SCIM_BEARER_TOKEN` (see `./script/show-scim-token.sh`)
- [ ] Entra/Okta SCIM app → base URL `https://auth.yourcompany.com/scim/v2`
- [ ] Provision Users + Groups; verify with `GET /scim/v2/Schemas`

### 5. Observability & compliance

- [ ] Prometheus scrape `/actuator/prometheus`
- [ ] Ship audit logs — [siem-integration.md](./siem-integration.md)
- [ ] Pen test using [compliance/penetration-test-checklist.md](./compliance/penetration-test-checklist.md)

## Remaining gaps (roadmap to 9+/10 everywhere)

| Gap | Impact | Priority |
|-----|--------|----------|
| SAML **IdP** (apps that only accept SAML from IdP) | Legacy SaaS | High |
| Custom API scopes (`orders:read`, etc.) | Fine-grained auth | High |
| Per-tenant SCIM bearer tokens | Multi-tenant IT | Medium |
| Branded Universal Login (React) | Enterprise UX | Medium |
| Webhooks / Actions | Okta parity | Medium |
| Home realm discovery (email → IdP) | Large orgs | Medium |
| Conditional access / device trust | Regulated industries | Low |

## Related docs

- [sso-onboarding.md](./sso-onboarding.md) — connect apps step-by-step
- [integration-brightstatus.md](./integration-brightstatus.md) — reference OIDC client
- [enterprise-roadmap.md](./enterprise-roadmap.md) — phase tracking
- [FigJam SSO board](https://www.figma.com/board/SPGN21weWZXFKrg95Vlz91) — architecture diagrams
