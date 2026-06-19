# Penetration test checklist

Use this checklist for internal security testing or as a scope document for a third-party penetration test firm.

## Pre-engagement

- [ ] Staging environment mirrors production (RS256, Redis, RBAC)
- [ ] Test accounts created (admin, developer, auditor, standard user)
- [ ] Out-of-scope systems documented (e.g. managed PostgreSQL control plane)
- [ ] Emergency contact and rollback plan agreed

## Authentication & session

- [ ] Brute force on `/login` and `/portal/login` (rate limits effective?)
- [ ] Account lockout after failed attempts
- [ ] MFA bypass attempts (TOTP, backup codes)
- [ ] Session fixation / hijacking on portal (Redis session cookies)
- [ ] OAuth PKCE bypass on public clients
- [ ] Authorization code reuse
- [ ] Refresh token rotation and revocation

## OAuth / OIDC

- [ ] `redirect_uri` open redirect / mismatch attacks
- [ ] Scope escalation via token request
- [ ] `client_credentials` with stolen secret
- [ ] JWT alg=none / key confusion (RS256 vs HS256)
- [ ] Token introspection information disclosure

## Portal & admin

- [ ] Horizontal privilege escalation (access other tenant data)
- [ ] Vertical privilege escalation (developer → admin)
- [ ] CSRF on portal forms
- [ ] IDOR on `/portal/users/{id}/*`
- [ ] Bootstrap API key exposure

## Internal & infrastructure

- [ ] `/internal/**` reachable from internet (must fail)
- [ ] SCIM API without bearer token
- [ ] SQL injection on all inputs
- [ ] SSRF via federation IdP URLs
- [ ] SAML signature validation bypass

## Reporting template

| Finding | Severity | CVSS | Remediation | Retest date |
|---------|----------|------|-------------|-------------|
| _Example: open redirect_ | Medium | 4.3 | Validate redirect URIs | _TBD_ |

## Post-test

- [ ] All Critical/High findings remediated or accepted with compensating controls
- [ ] Retest confirmed fixes
- [ ] Report stored securely (not in public repo)
- [ ] Update [soc2-control-mapping.md](./soc2-control-mapping.md) evidence section
