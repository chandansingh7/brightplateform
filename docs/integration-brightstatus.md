# BrightStatus ↔ BrightPlateform Integration

This guide wires **BrightStatus** (OAuth2 relying party) to **BrightGate** (OIDC provider) using the **LumenID** client SDK.

## Architecture

```text
BrightStatus (port 8081)
    │
    │ LumenID SDK
    ▼
BrightGate (port 8080)
    │
    ▼
PostgreSQL
```

BrightStatus never stores passwords. Users authenticate on BrightGate; BrightStatus receives tokens and validates JWT access tokens for API routes.

## Prerequisites

1. BrightPlateform running locally (`docker compose up -d`, `./gradlew :brightgate:bootRun`)
2. JWT secret configured in BrightPlateform `.env`:
   ```bash
   BRIGHTPLATEFORM_JWT_SECRET=$(openssl rand -base64 64)
   ```
3. A user in the default tenant with a password set
4. Pre-seeded OIDC client `brightstatus-local` (Flyway `V4__brightstatus_local_client.sql`)

## Gradle dependency

In the BrightStatus repo (`com.brightstatus`), add LumenID:

**Option A — composite build (local dev)**

```groovy
// settings.gradle
includeBuild('../brightplateform') {
    dependencySubstitution {
        substitute module('com.brightsso:lumenid') using project(':lumenid')
    }
}

// app/build.gradle
dependencies {
    implementation 'com.brightsso:lumenid:0.1.0-SNAPSHOT'
}
```

**Option B — project reference in a monorepo workspace**

```groovy
dependencies {
    implementation project(':lumenid')
}
```

## BrightStatus configuration

`application.yml`:

```yaml
server:
  port: 8081

bright:
  plateform:
    issuer: ${BRIGHTPLATEFORM_ISSUER:http://localhost:8080}
    client-id: brightstatus-local
    redirect-uri: http://localhost:8081/login/oauth2/code/brightstatus
    jwt-secret: ${BRIGHTPLATEFORM_JWT_SECRET:}
```

Environment variables (never commit secrets):

| Variable | Description |
|----------|-------------|
| `BRIGHTPLATEFORM_ISSUER` | BrightGate base URL |
| `BRIGHTPLATEFORM_JWT_SECRET` | Same secret as BrightGate (for HS256 access token validation) |

## LumenID login flow

```java
BrightPlateformConfig config = new BrightPlateformConfig(
        URI.create(issuer),
        clientId,
        URI.create(redirectUri)
);

OidcClient oidcClient = new OidcClient(config);

// 1. Start login — store pkceSession in HTTP session
LoginRequest login = oidcClient.beginLogin();
session.setAttribute("pkceSession", login.pkceSession());
response.sendRedirect(login.authorizationUrl().toString());

// 2. OAuth callback handler
PkceSession pkceSession = (PkceSession) session.getAttribute("pkceSession");
OidcTokens tokens = oidcClient.handleAuthorizationCallback(request.getRequestURI(), pkceSession);
tokenStore.save(session.getId(), tokens.accessToken(), tokens.refreshToken());

// 3. Validate access token on protected requests
JwtAccessTokenValidator validator = new JwtAccessTokenValidator(URI.create(issuer));
AccessTokenClaims claims = validator.validate(accessToken, jwtSecret);
```

## Spring Security (recommended)

Add to BrightStatus `build.gradle`:

```groovy
implementation 'org.springframework.boot:spring-boot-starter-oauth2-client'
implementation 'org.springframework.boot:spring-boot-starter-oauth2-resource-server'
implementation project(':lumenid') // or com.brightsso:lumenid coordinate
```

`application.yml` Spring OAuth2 client (alternative to manual LumenID flow):

```yaml
spring:
  security:
    oauth2:
      client:
        registration:
          brightstatus:
            provider: brightplateform
            client-id: brightstatus-local
            authorization-grant-type: authorization_code
            redirect-uri: "{baseUrl}/login/oauth2/code/{registrationId}"
            scope: openid, profile
            client-authentication-method: none
        provider:
          brightplateform:
            issuer-uri: ${BRIGHTPLATEFORM_ISSUER:http://localhost:8080}
```

Resource server JWT validation (HS256 shared secret):

```yaml
spring:
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: ${BRIGHTPLATEFORM_ISSUER:http://localhost:8080}
```

For HS256 with a symmetric secret, configure a `JwtDecoder` bean using the same secret as BrightGate, or use LumenID's `JwtAccessTokenValidator` in a custom filter.

Example security filter chain:

```java
http
    .authorizeHttpRequests(auth -> auth
        .requestMatchers("/", "/login/**", "/oauth2/**", "/actuator/health").permitAll()
        .anyRequest().authenticated()
    )
    .oauth2Login(Customizer.withDefaults());
```

## Registered client details

| Field | Value |
|-------|-------|
| `client_id` | `brightstatus-local` |
| Type | Public (PKCE required, no client secret) |
| Redirect URI | `http://localhost:8081/login/oauth2/code/brightstatus` |
| Scopes | `openid`, `profile` |

## End-to-end local test

1. Start BrightPlateform:
   ```bash
   docker compose up -d
   ./gradlew :brightgate:bootRun
   ```

2. Create a user (if needed):
   ```bash
   curl -X POST http://localhost:8080/internal/users \
     -H "Content-Type: application/json" \
     -d '{
       "tenantId": "00000000-0000-0000-0000-000000000001",
       "email": "user@example.com",
       "displayName": "Test User",
       "roleIds": []
     }'
   ```

3. Set the user password via BrightGate admin/internal API (Phase 5) or integration test helpers.

4. Start BrightStatus on port **8081** and open `http://localhost:8081`.

5. Login redirects to BrightGate → back to BrightStatus with tokens.

6. Verify discovery document:
   ```bash
   curl http://localhost:8080/.well-known/openid-configuration
   ```

## Token refresh

```java
OidcTokens refreshed = oidcClient.refreshTokens(refreshToken);
tokenStore.save(sessionKey, refreshed.accessToken(), refreshed.refreshToken());
```

## Troubleshooting

| Issue | Fix |
|-------|-----|
| `redirect_uri mismatch` | BrightStatus callback must exactly match registered URI |
| `PKCE verification failed` | Store `PkceSession` server-side; pass same `code_verifier` at token exchange |
| `invalid_token` on API calls | Use same `BRIGHTPLATEFORM_JWT_SECRET` in BrightStatus as BrightGate |
| `issuer` mismatch | `bright.plateform.issuer` must match in both apps |

## Next steps (Phase 5)

- Admin API to set user passwords without DB access
- JWKS endpoint (move from HS256 to RS256 for production)
- Token introspection endpoint
- Rate limiting on `/oauth2/token`
