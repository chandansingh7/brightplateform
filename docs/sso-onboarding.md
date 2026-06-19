# BrightPlateform SSO Onboarding Guide

Connect your applications to **BrightGate** — the central identity provider (IdP) for the Bright product family. This guide covers architecture, single sign-on (SSO) behavior, first-time app registration, and step-by-step integration.

**Visual diagrams (FigJam):** [BrightPlateform SSO board](https://www.figma.com/board/SPGN21weWZXFKrg95Vlz91)

---

## Table of contents

1. [What BrightGate provides](#1-what-brightgate-provides)
2. [Architecture overview](#2-architecture-overview)
3. [SSO across multiple apps](#3-sso-across-multiple-apps)
4. [First-time app registration flow](#4-first-time-app-registration-flow)
5. [Connect your application (checklist)](#5-connect-your-application-checklist)
6. [Configuration examples](#6-configuration-examples)
7. [Testing locally](#7-testing-locally)
8. [Troubleshooting](#8-troubleshooting)
9. [Related documentation](#9-related-documentation)

---

## 1. What BrightGate provides

| Capability | Details |
|------------|---------|
| **Central login page** | End users sign in at `http://localhost:8080/login` (password, passkey, external IdP) |
| **OAuth2 / OIDC provider** | Authorization code + PKCE, token endpoint, discovery document |
| **Developer portal** | Register apps, manage users, audit — `http://localhost:8080/portal/login` |
| **SSO session** | One BrightGate login can cover multiple connected apps (same browser) |
| **Per-app tokens** | Each app receives its own access and refresh tokens |

**Important:** The portal login (`/portal/login`) is for **admins/developers**. App end-users never use it — they are redirected to `/login` through the OAuth flow.

---

## 2. Architecture overview

```text
┌─────────────────────────────────────────────────────────────────┐
│                        Client applications                       │
│  BrightStatus :8081    Your App :8082    Developer Portal       │
└────────────┬──────────────────┬──────────────────┬──────────────┘
             │ OAuth redirect   │ OAuth redirect   │ Admin UI
             ▼                  ▼                  ▼
┌─────────────────────────────────────────────────────────────────┐
│                    BrightGate :8080 (SSO Gateway)                │
│         /login  ·  /oauth2/authorize  ·  /oauth2/token           │
└────────────┬────────────────────────────────────┬───────────────┘
             │                                    │
             ▼                                    ▼
┌─────────────────────────┐      ┌──────────────────────────────┐
│ OAuth2 / OIDC engine    │      │ IAM (users, clients, roles)  │
└────────────┬────────────┘      └──────────────┬───────────────┘
             │                                   │
             ▼                                   ▼
┌─────────────────────────┐      ┌──────────────────────────────┐
│ PostgreSQL              │      │ Redis (SSO sessions, prod)   │
│ codes, tokens, users    │      │ shared login across replicas │
└─────────────────────────┘      └──────────────────────────────┘
             │
             ▼ (optional)
┌─────────────────────────┐
│ External SAML/OIDC IdPs │
└─────────────────────────┘
```

**Data flow summary**

- Apps **never** store user passwords.
- Apps redirect users to BrightGate, receive an authorization **code**, then exchange it for **tokens**.
- BrightGate stores the interactive login session (cookie on `:8080`); apps store their own tokens.

---

## 3. SSO across multiple apps

When a user logs into **App 1**, then opens **App 2** in the same browser:

1. App 2 redirects to BrightGate `/oauth2/authorize`.
2. BrightGate finds an existing SSO session → **skips the password prompt**.
3. App 2 may show a **consent screen** the first time (per client + scopes).
4. App 2 receives **its own** access and refresh tokens.

```mermaid
sequenceDiagram
    participant User
    participant App1
    participant BrightGate
    participant App2

    User->>App1: Open protected page
    App1->>BrightGate: GET /oauth2/authorize
    BrightGate-->>User: Show /login
    User->>BrightGate: Password or passkey
    BrightGate-->>App1: Redirect with code
    App1->>BrightGate: POST /oauth2/token
    BrightGate-->>App1: access_token
    App1-->>User: Logged into App1

    User->>App2: Open protected page later
    App2->>BrightGate: GET /oauth2/authorize
    BrightGate-->>App2: SSO session valid — skip login
    App2->>BrightGate: POST /oauth2/token
    BrightGate-->>App2: access_token
    App2-->>User: Logged into App2
```

| Shared | Not shared |
|--------|------------|
| BrightGate login session | Access tokens |
| User identity | Refresh tokens |
| Consent (per client, in session) | App-specific sessions |

---

## 4. First-time app registration flow

Use this when a **developer** connects a **new** application for the first time.

```mermaid
sequenceDiagram
    participant Developer
    participant DevPortal
    participant BrightGate
    participant NewApp
    participant EndUser

    Developer->>DevPortal: Sign in at /portal/login
    DevPortal-->>Developer: Admin dashboard
    Developer->>DevPortal: Register application
    DevPortal->>BrightGate: Save client_id, redirect URI, scopes
    BrightGate-->>DevPortal: Application created
    DevPortal-->>Developer: Show client_id and redirect URI
    Developer->>NewApp: Add OAuth config with client_id
    EndUser->>NewApp: Click Sign in
    NewApp->>BrightGate: GET /oauth2/authorize
    BrightGate-->>EndUser: Login page
    EndUser->>BrightGate: Credentials or passkey
    BrightGate-->>NewApp: Redirect with code
    NewApp->>BrightGate: POST /oauth2/token (PKCE)
    BrightGate-->>NewApp: access_token + refresh_token
    NewApp-->>EndUser: Logged into NewApp
```

**Passkeys:** Register passkeys in the portal first (**Users → Passkeys**) before using “Continue with passkey” on `/login`.

---

## 5. Connect your application (checklist)

### Prerequisites

- [ ] BrightPlateform running (`docker compose up -d`, `./script/run-production.sh` or `./gradlew :brightgate:bootRun`)
- [ ] `.env` configured (JWT secret, DB password, portal admin password)
- [ ] A user exists in the default tenant (portal bootstrap creates `admin@localhost`)

### Step 1 — Sign in to the developer portal

| Field | Value |
|-------|-------|
| URL | http://localhost:8080/portal/login |
| Email | `admin@localhost` (or your `BRIGHTPLATEFORM_PORTAL_ADMIN_EMAIL`) |
| Password | From `.env` → `BRIGHTPLATEFORM_PORTAL_ADMIN_PASSWORD` |

### Step 2 — Register the application

1. Go to **Applications → Register application**.
2. Set **name** (e.g. “My Second App”).
3. Set **client type** to `public` for browser/SPA apps (PKCE, no client secret).
4. Set **redirect URIs** — must match **exactly** what your app uses:

   ```text
   http://localhost:8082/login/oauth2/code/my-app
   ```

5. Select scopes: `openid`, `profile` (minimum).
6. Save and copy the **`client_id`**.

### Step 3 — Configure your app

Point your app at BrightGate as the OIDC issuer:

| Setting | Value |
|---------|-------|
| Issuer | `http://localhost:8080` |
| Authorization endpoint | `http://localhost:8080/oauth2/authorize` |
| Token endpoint | `http://localhost:8080/oauth2/token` |
| Discovery | `http://localhost:8080/.well-known/openid-configuration` |
| Client ID | From portal registration |
| Grant type | `authorization_code` + PKCE (`S256`) |

### Step 4 — Implement the login redirect

Your app must redirect unauthenticated users to:

```text
GET /oauth2/authorize
  ?response_type=code
  &client_id=YOUR_CLIENT_ID
  &redirect_uri=YOUR_REDIRECT_URI
  &scope=openid profile
  &state=RANDOM_STATE
  &code_challenge=PKCE_CHALLENGE
  &code_challenge_method=S256
```

On callback, exchange the `code` at `POST /oauth2/token` with the PKCE `code_verifier`.

### Step 5 — Protect API routes

Validate the JWT access token on protected routes (shared secret for HS256, or JWKS for RS256). See [integration-brightstatus.md](./integration-brightstatus.md).

### Step 6 — Verify SSO with a second app (optional)

1. Register a second app on a different port (e.g. `:8082`).
2. Log into App 1 → open App 2 → confirm password is **not** asked again.

---

## 6. Configuration examples

### Spring Security OAuth2 client

```yaml
spring:
  security:
    oauth2:
      client:
        registration:
          myapp:
            provider: brightplateform
            client-id: YOUR_CLIENT_ID
            authorization-grant-type: authorization_code
            redirect-uri: "{baseUrl}/login/oauth2/code/{registrationId}"
            scope: openid, profile
            client-authentication-method: none
        provider:
          brightplateform:
            issuer-uri: http://localhost:8080
```

### LumenID SDK (Java)

```java
BrightPlateformConfig config = new BrightPlateformConfig(
    URI.create("http://localhost:8080"),
    "your-client-id",
    URI.create("http://localhost:8082/login/oauth2/code/my-app")
);

OidcClient oidcClient = new OidcClient(config);
LoginRequest login = oidcClient.beginLogin();
// Store login.pkceSession() in your app's HTTP session
// Redirect user to login.authorizationUrl()
```

Full BrightStatus example: [integration-brightstatus.md](./integration-brightstatus.md).

### Pre-seeded example client

| Field | Value |
|-------|-------|
| `client_id` | `brightstatus-local` |
| Redirect URI | `http://localhost:8081/login/oauth2/code/brightstatus` |
| Scopes | `openid`, `profile` |

---

## 7. Testing locally

```bash
# 1. Start infrastructure
docker compose up -d

# 2. Run BrightGate
./script/run-production.sh
# or: ./gradlew :brightgate:bootRun

# 3. Verify discovery document
curl http://localhost:8080/.well-known/openid-configuration

# 4. Open Swagger (dev only)
open http://localhost:8080/docs
```

**End-to-end test**

1. Start your app on its registered port.
2. Open a protected page → redirect to BrightGate `/login`.
3. Sign in → redirect back with `?code=...`.
4. App exchanges code → user is authenticated.

---

## 8. Troubleshooting

| Symptom | Likely cause | Fix |
|---------|--------------|-----|
| `redirect_uri mismatch` | URI in app ≠ registered URI | Match exactly in portal (scheme, host, port, path) |
| `missing authorize request` on `/login` | Opened `/login` directly, not from an app | Start login from your app's OAuth redirect |
| `PKCE verification failed` | Lost `code_verifier` between authorize and token | Store PKCE session server-side in your app |
| Passkey button fails | No passkey registered | Portal → Users → Passkeys → Register |
| `admin@localhost` rejected on portal | Email validation | Use portal login (type=text); already fixed in portal |
| SSO not working across apps | Different browser / session expired | Same browser; check Redis sessions in production |
| `invalid_token` on API | JWT secret mismatch | Same `BRIGHTPLATEFORM_JWT_SECRET` in app and BrightGate |

---

## 9. Related documentation

| Document | Description |
|----------|-------------|
| [integration-brightstatus.md](./integration-brightstatus.md) | Full BrightStatus + LumenID integration |
| [api-reference.md](./api-reference.md) | OAuth, SCIM, WebAuthn API reference |
| [production-deployment.md](./production-deployment.md) | Redis HA, production profile |
| [FigJam SSO board](https://www.figma.com/board/SPGN21weWZXFKrg95Vlz91) | Architecture, sequence, and connect diagrams |

---

## Quick reference

| URL | Purpose |
|-----|---------|
| http://localhost:8080/login | End-user OAuth login |
| http://localhost:8080/portal/login | Developer/admin portal |
| http://localhost:8080/oauth2/authorize | Start OAuth flow |
| http://localhost:8080/oauth2/token | Exchange code / refresh tokens |
| http://localhost:8080/.well-known/openid-configuration | OIDC discovery |

**Export to PDF:** Open this file in VS Code, Cursor, or any Markdown viewer and use **Print → Save as PDF**, or run:

```bash
# Optional: if you have pandoc installed
pandoc docs/sso-onboarding.md -o docs/sso-onboarding.pdf
```
