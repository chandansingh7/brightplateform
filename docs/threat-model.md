# BrightPlateform Threat Model

> STRIDE-oriented overview for the self-hosted SSO/IAM platform (BrightGate + BrightIdentity + BrightAuth).

## System boundary

| In scope | Out of scope (initial release) |
|----------|--------------------------------|
| BrightGate (OIDC provider) | BrightStatus app internals |
| BrightIdentity (users, clients) | External SAML IdPs |
| BrightAuth (passwords, JWT, MFA) | DDoS at network edge |
| LumenID (client SDK) | Physical datacenter security |

## Assets

1. **User credentials** — password hashes, TOTP secrets (encrypted at rest)
2. **Tokens** — access tokens, refresh tokens, authorization codes
3. **Signing keys** — `BRIGHTPLATEFORM_JWT_SECRET`, `BRIGHTPLATEFORM_MFA_ENCRYPTION_KEY`
4. **OIDC client registry** — redirect URIs, client IDs
5. **Audit logs** — security-relevant events

## Trust zones

```text
Internet / BrightStatus
        │
        ▼
  BrightGate (DMZ / public)
        │
        ▼
  PostgreSQL (private network)
```

BrightGate is the only public-facing component. Database and secrets never leave the private zone.

## STRIDE summary

| Threat | Mitigation (implemented) | Residual risk |
|--------|--------------------------|---------------|
| **Spoofing** | Password auth, MFA (TOTP), PKCE for public clients | Admin API key must be rotated; no WebAuthn yet |
| **Tampering** | JWT HMAC signatures, HTTPS required in production | HS256 shared secret — migrate to RS256 + JWKS |
| **Repudiation** | `audit_logs` for login, token, MFA, password events | No external SIEM integration yet |
| **Information disclosure** | Secrets via env vars; TOTP secrets AES-GCM encrypted; tokens hashed at rest | Logs may contain IPs; review log retention |
| **Denial of service** | Rate limits on `/login`, `/login/mfa`, `/oauth2/token` | In-memory limiter — use Redis/API gateway in prod |
| **Elevation of privilege** | Account lockout; MFA step-up; admin behind API key | `/internal/**` unauthenticated — restrict by network |

## Authentication flows

### OIDC authorization code + PKCE

- Public clients (`brightstatus-local`) require PKCE (`S256`)
- Authorization codes are single-use, short-lived (5 min), stored as SHA-256 hashes
- Refresh tokens stored as hashes; rotation on refresh grant

### MFA (TOTP)

- Optional per user, enrolled via admin UI
- Login flow: password → `/login/mfa` → session established
- Secrets encrypted with `BRIGHTPLATEFORM_MFA_ENCRYPTION_KEY` (AES-GCM)

## High-priority residual risks

1. **`/internal/**` APIs are open** — protect with network policy, mTLS, or API gateway in production.
2. **HS256 JWT** — consuming apps need the shared secret; prefer RS256 + JWKS for multi-service deployments.
3. **CSRF disabled** — acceptable for bearer-token APIs; login forms are server-rendered POSTs — consider CSRF tokens for admin UI.
4. **In-memory rate limiting** — does not work across multiple BrightGate replicas; use Redis or edge rate limiting.
5. **Admin UI** — protected by `BRIGHTPLATEFORM_ADMIN_API_KEY` session; disable by leaving key unset.

## Configuration checklist (production)

- [ ] Set strong `BRIGHTPLATEFORM_JWT_SECRET` (64+ bytes, base64)
- [ ] Set unique `BRIGHTPLATEFORM_MFA_ENCRYPTION_KEY`
- [ ] Set `BRIGHTPLATEFORM_ADMIN_API_KEY` only if admin UI needed
- [ ] Terminate TLS at load balancer or BrightGate
- [ ] Restrict PostgreSQL to private network
- [ ] Block `/internal/**` from public internet
- [ ] Enable log shipping for `audit_logs`
- [ ] Review registered redirect URIs regularly

## Incident response hooks

Audit actions to monitor:

- `USER_LOGIN_FAILED` spikes → credential stuffing
- `RATE_LIMIT_EXCEEDED` → brute force or abuse
- `USER_MFA_FAILED` → MFA bypass attempts
- `OAUTH_TOKEN_ISSUED` anomalies → token farming

## Roadmap (post Phase 5)

- RS256 + JWKS endpoint
- Token introspection (`/oauth2/introspect`)
- Redis session store + distributed rate limiting
- WebAuthn / passkeys
- SAML federation (if required)
