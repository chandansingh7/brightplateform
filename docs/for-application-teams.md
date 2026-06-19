# BrightPlateform — what your application gets (and should not rebuild)

Use this document when onboarding a **new application** to the Bright product family. Share it with app developers, architects, or AI assistants so they integrate with **BrightPlateform** instead of building duplicate identity, SSO, or admin tooling.

**BrightPlateform** is the shared identity layer. **BrightGate** (`:8080` by default) is the deployable gateway your apps talk to.

---

## One-minute summary

| Your app should… | BrightPlateform already… |
|------------------|---------------------------|
| Redirect users to sign in | Hosts universal login at `/login` |
| Store OAuth `client_id` + redirect URIs | Registers clients in the developer portal |
| Validate JWT access tokens | Issues signed tokens (HS256 dev / RS256 prod) |
| Call UserInfo or read token claims | Provides OIDC UserInfo + standard claims |
| — | Manages users, roles, MFA, passkeys, audit |
| — | Federates Azure AD, Okta, SAML, LDAP |
| — | Provisions users via SCIM from Entra/Okta |
| — | Shares SSO across all connected apps (one login, many apps) |

**Rule of thumb:** If it touches passwords, corporate IdPs, user directories, or token issuance — **do not build it in your app**. Connect via OIDC.

---

## What BrightPlateform provides out of the box

### End-user authentication (your customers / employees)

| Feature | Endpoint / mechanism | Your app uses it by… |
|---------|----------------------|----------------------|
| Universal login page | `GET /login` | Redirecting to `/oauth2/authorize` |
| OAuth 2.0 / OpenID Connect | `/oauth2/authorize`, `/oauth2/token` | Standard OIDC client library |
| Discovery document | `/.well-known/openid-configuration` | Configuring issuer URL only |
| SSO session | Cookie on BrightGate | Users sign in once; second app skips password |
| PKCE | `code_challenge` / `code_verifier` | Required for public/SPA clients |
| Refresh tokens | `POST /oauth2/token` (`grant_type=refresh_token`) | Silent token renewal |
| Logout (RP-initiated) | `end_session_endpoint` in discovery | Redirect after local session clear |
| Passkeys (WebAuthn) | `/login` + `/webauthn/*` | Users register passkeys in portal first |
| MFA (TOTP) | Portal user management | Enforced per user in IAM |
| Branded login | Portal → Login branding | Title, logo, colors on `/login` |
| Home realm discovery | `GET /login/idp-hint?email=` | Email domain → corporate IdP hint |

### Corporate / federated login (IT connects once, all apps benefit)

| Feature | Where configured | What your app does |
|---------|------------------|-------------------|
| Azure AD / OIDC IdP | Portal → Identity providers | **Nothing** — users pick IdP on `/login` |
| SAML service provider | Portal → Identity providers | **Nothing** |
| LDAP | Portal → Identity providers | **Nothing** |
| Tenant-scoped IdPs | Per-tenant in portal | OAuth `client_id` resolves tenant at login |

Your app never stores corporate credentials. BrightGate handles federation; your app only receives OIDC tokens for **your** registered client.

### Developer & admin operations (not for end-users)

| Feature | URL | Purpose |
|---------|-----|---------|
| Developer portal | `/portal/login` → `/portal` | Register apps, users, IdPs, SCIM tokens, branding |
| Admin console (optional) | `/admin` | Angular dashboard stub; **portal is the full admin UI** |
| Audit log | Portal → Audit | Who did what in IAM |
| API scopes (custom) | Portal → API scopes | e.g. `orders:read` on access tokens |
| SCIM tokens (per tenant) | Portal → SCIM tokens | Entra/Okta provisions users into BrightPlateform |

### User provisioning (IT / HR systems)

| Feature | Base URL | Auth |
|---------|----------|------|
| SCIM 2.0 | `/scim/v2` | Bearer token (portal or env) |
| Schemas / ResourceTypes | `/scim/v2/Schemas`, `/scim/v2/ResourceTypes` | Same bearer |
| Users & Groups | `/scim/v2/Users`, `/scim/v2/Groups` | Entra/Okta SCIM app |

Your application **does not** implement SCIM. IT points Entra/Okta at BrightGate; users appear in IAM and can sign in to your app via OIDC.

### Security & operations (platform team)

| Feature | Notes |
|---------|-------|
| Multi-tenant IAM | Users, apps, IdPs scoped by tenant |
| JWT signing | HS256 (dev) or RS256 + JWKS (production) |
| Redis sessions | Production HA across replicas |
| Rate limiting | Gateway-level |
| Audit export | SIEM integration ([siem-integration.md](./siem-integration.md)) |
| Prometheus / health | `/actuator/health`, `/actuator/prometheus` |

---

## What your application must still own

BrightPlateform is **identity**, not your product logic.

| Your app owns | BrightPlateform does not |
|---------------|--------------------------|
| Product UI and routes | Business screens |
| Authorization (what a user can do **in your app**) | App-specific permissions — use roles/scopes from token or your DB |
| Session after login (cookie, memory, etc.) | Only the BrightGate SSO cookie |
| `client_id`, redirect URIs, scopes **for your app** | Registration in portal — you copy values into config |
| API routes and data | Your domain models |
| Calling your backend with `Authorization: Bearer` | Validating that token (your middleware) |

**Identity vs authorization:** BrightPlateform answers *who* the user is. Your app decides *what they can access* inside your product (unless you adopt custom API scopes from the portal).

---

## What NOT to build in a new application

Do **not** duplicate these in each app:

- [ ] User password storage or reset flows (use OIDC + portal user admin)
- [ ] Login page with username/password (use `/login` via OAuth redirect)
- [ ] OAuth/OIDC server or token issuer
- [ ] SAML/OIDC federation to Azure AD / Okta
- [ ] SCIM endpoint or user sync from Entra
- [ ] Central admin UI for IAM (use `/portal`)
- [ ] Shared SSO cookie across Bright apps (BrightGate session handles this)
- [ ] MFA / passkey enrollment server (portal + `/login`)
- [ ] Corporate email → IdP routing (home realm discovery on BrightGate)

If you need one of these inside a single app, **stop and use BrightPlateform** (or extend the platform once for everyone).

---

## Minimum integration checklist (new app)

Copy this checklist for each new application.

### 1. Register in the developer portal

1. Open **http://localhost:8080/portal/login** (production: `https://auth.yourcompany.com/portal/login`).
2. **Applications → Register application**.
3. Set **redirect URIs** exactly (scheme, host, port, path).
4. Choose **public** (SPA/mobile + PKCE) or **confidential** (server-side + secret).
5. Scopes: at minimum `openid` + `profile`; add `email` if needed.
6. Copy **`client_id`** (and `client_secret` if confidential).

### 2. Configure OIDC in your app

| Setting | Value |
|---------|-------|
| Issuer | `http://localhost:8080` (or your production issuer) |
| Discovery | `{issuer}/.well-known/openid-configuration` |
| Client ID | From portal |
| Redirect URI | Must match portal registration exactly |
| Grant | Authorization code + **PKCE** (public clients) |

Use a standard OIDC library (Spring Security OAuth2, Auth.js, oidc-client-ts, etc.) — do not hand-roll OAuth unless necessary.

### 3. Protect routes

- Unauthenticated users → redirect to `/oauth2/authorize`.
- On callback → exchange code at `/oauth2/token`.
- Store access token (and refresh token if needed) in your app session.
- Validate JWT on API requests (issuer, audience, expiry, signature).

### 4. Optional but recommended

- [ ] Register a **second test app** to verify SSO (login once, second app skips password).
- [ ] Configure **custom API scopes** in portal if your API needs fine-grained scopes.
- [ ] Document your app’s `client_id` and redirect URIs in your repo’s README (not secrets).

---

## Standard URLs (local development)

Replace host in production with your public issuer (e.g. `https://auth.yourcompany.com`).

| Purpose | URL |
|---------|-----|
| OIDC discovery | http://localhost:8080/.well-known/openid-configuration |
| Authorize | http://localhost:8080/oauth2/authorize |
| Token | http://localhost:8080/oauth2/token |
| UserInfo | http://localhost:8080/userinfo |
| End-user login (via OAuth) | http://localhost:8080/login |
| Developer portal sign-in | http://localhost:8080/portal/login |
| Swagger / API docs | http://localhost:8080/docs |
| Health | http://localhost:8080/health |

**Do not** use port `5173` for portal or login — that is only the optional Angular admin dev server. Always use **8080** (or your deployed BrightGate URL) for IAM.

---

## SSO behavior across Bright apps

```text
User logs into App A  →  BrightGate SSO session created
User opens App B      →  OAuth authorize sees session  →  no password prompt
App B gets its own access_token (not App A's token)
```

Each app has its own `client_id`, tokens, and consent record. The **login experience** is shared; **tokens are not**.

---

## Roles: who does what

| Task | Platform / IAM team | Application team |
|------|---------------------|------------------|
| Run BrightGate, DB, Redis | ✓ | |
| Register OIDC client for app | ✓ (portal) | Provide redirect URIs |
| Implement OAuth redirect in app | | ✓ |
| Add Azure AD / SAML IdP | ✓ (portal) | |
| SCIM from Entra/Okta | ✓ (portal + IT) | |
| App-specific permissions | | ✓ |
| Branded login for tenant | ✓ (portal) | Request assets/copy |
| JWT validation middleware | | ✓ |

---

## Configuration template (paste into your app docs)

```yaml
# Example — adjust for your framework
oidc:
  issuer: http://localhost:8080
  client_id: YOUR_CLIENT_ID_FROM_PORTAL
  redirect_uri: http://localhost:YOUR_PORT/login/oauth2/code/your-app
  scopes: openid profile email
  # public client: use PKCE, no secret
  # confidential client: client_secret from portal
```

Production:

```yaml
oidc:
  issuer: https://auth.yourcompany.com
  # Use discovery URL; validate JWT via JWKS when RS256 is enabled
```

---

## SDK and reference implementations

| Resource | Location |
|----------|----------|
| OIDC client SDK | `lumenid/` module in this repo |
| Reference app integration | [integration-brightstatus.md](./integration-brightstatus.md) |
| Step-by-step SSO guide | [sso-onboarding.md](./sso-onboarding.md) |
| API reference + Swagger | [api-reference.md](./api-reference.md) |
| Enterprise features | [enterprise-readiness.md](./enterprise-readiness.md) |

---

## FAQ for new application teams

**Q: Should our app have its own admin login page?**  
A: No. End-users use BrightGate `/login` via OAuth. Your team uses `/portal/login` to manage IAM.

**Q: Can we store users in our app database?**  
A: Store an app-specific profile keyed by `sub` (OIDC subject) from the token. Master user records live in BrightPlateform IAM (or are provisioned via SCIM).

**Q: We need Azure AD login.**  
A: Configure the IdP once in the portal. All OIDC apps automatically get federated login on `/login`.

**Q: We need to provision users from Entra.**  
A: IT configures SCIM to BrightGate `/scim/v2`. Your app does not implement provisioning.

**Q: What scopes should we request?**  
A: Start with `openid profile`. Add `email` if you need email in UserInfo. Add custom API scopes from the portal if your API validates scope claims.

**Q: Is the Angular app at `/admin` required?**  
A: No. The **developer portal** at `/portal` is the full admin UI. `/admin` is an optional Brightrail starter.

**Q: Where do we get stuck most often?**  
A: Redirect URI mismatch (must match portal exactly), wrong issuer URL, or validating JWT with wrong algorithm/secret in production.

---

## Related documentation

- [sso-onboarding.md](./sso-onboarding.md) — detailed connect-your-app walkthrough
- [api-reference.md](./api-reference.md) — OAuth, SCIM, WebAuthn APIs
- [production-deployment.md](./production-deployment.md) — RS256, Redis, K8s
- [enterprise-readiness.md](./enterprise-readiness.md) — capability matrix and gaps

---

*BrightPlateform — shared SSO + IAM for the Bright product family. Connect once; do not rebuild identity in every app.*
