# BrightPlateform API reference

BrightGate exposes OAuth2/OIDC, SCIM 2.0, internal ops, and WebAuthn APIs. **Interactive documentation** is available via Swagger UI.

## Swagger UI

Start BrightGate locally:

```bash
./script/run.sh
```

Then open:

| Link | Description |
|------|-------------|
| [http://localhost:8080/docs](http://localhost:8080/docs) | Redirects to Swagger UI |
| [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html) | Full interactive API explorer |

Use the **Authorize** button in Swagger UI to set:

- **bearerAuth** — OAuth2 access token (`Authorization: Bearer …`)
- **adminApiKey** — `X-Admin-Api-Key` header for internal endpoints
- **scimBearer** — SCIM bearer token

### OpenAPI machine-readable specs

```bash
# Full spec (JSON)
curl http://localhost:8080/v3/api-docs

# Full spec (YAML)
curl http://localhost:8080/v3/api-docs.yaml -o openapi.yaml

# Grouped specs
curl http://localhost:8080/v3/api-docs/oauth
curl http://localhost:8080/v3/api-docs/scim
curl http://localhost:8080/v3/api-docs/internal
curl http://localhost:8080/v3/api-docs/webauthn
```

Import `openapi.yaml` into Postman, Insomnia, or code generators.

---

## Authentication overview

| API area | Auth method | Configure |
|----------|-------------|-----------|
| OAuth2 token / introspect | Client credentials in body or `private_key_jwt` | Portal → Applications |
| UserInfo | Bearer access token | From `/oauth2/token` |
| SCIM | Bearer token | `BRIGHTPLATEFORM_SCIM_BEARER_TOKEN` |
| Internal ops | `X-Admin-Api-Key` header | `BRIGHTPLATEFORM_ADMIN_API_KEY` |
| Developer portal | Email/password or bootstrap API key | `/portal/login` (HTML, not in Swagger) |

---

## OAuth2 / OIDC

Issuer: `BRIGHT_GATE_ISSUER` (default `http://localhost:8080`)

### Discovery

```http
GET /.well-known/openid-configuration
```

Returns authorization, token, userinfo, jwks, and introspection endpoints.

### Authorization code + PKCE (user login)

1. Redirect user to `/oauth2/authorize` with `response_type=code`, `client_id`, `redirect_uri`, `scope`, `state`, `code_challenge`, `code_challenge_method=S256`.
2. User signs in at `/login` if needed.
3. BrightGate redirects back with `?code=…&state=…`.
4. Exchange code at token endpoint.

### Token endpoint

```http
POST /oauth2/token
Content-Type: application/x-www-form-urlencoded
```

**Authorization code:**

```bash
curl -X POST http://localhost:8080/oauth2/token \
  -d grant_type=authorization_code \
  -d code=AUTH_CODE \
  -d redirect_uri=http://localhost:8081/login/oauth2/code/myapp \
  -d client_id=my-client \
  -d code_verifier=PKCE_VERIFIER
```

**Refresh token:**

```bash
curl -X POST http://localhost:8080/oauth2/token \
  -d grant_type=refresh_token \
  -d refresh_token=REFRESH_TOKEN \
  -d client_id=my-client
```

**Client credentials (service-to-service):**

```bash
curl -X POST http://localhost:8080/oauth2/token \
  -d grant_type=client_credentials \
  -d client_id=my-service-client \
  -d client_secret=SECRET \
  -d scope="openid profile"
```

Response:

```json
{
  "access_token": "eyJ…",
  "token_type": "Bearer",
  "expires_in": 900,
  "scope": "openid profile"
}
```

### UserInfo

```http
GET /userinfo
Authorization: Bearer ACCESS_TOKEN
```

### Token introspection (RFC 7662)

```http
POST /oauth2/introspect
Content-Type: application/x-www-form-urlencoded

token=ACCESS_OR_REFRESH_TOKEN&client_id=CLIENT_ID&client_secret=SECRET
```

### Revoke refresh token

```http
POST /oauth2/revoke
Content-Type: application/x-www-form-urlencoded

token=REFRESH_TOKEN
```

### JWKS (RS256)

```http
GET /.well-known/jwks.json
```

Use when `BRIGHTPLATEFORM_JWT_SIGNING_ALGORITHM=RS256`.

---

## SCIM 2.0

Base path: `/scim/v2`

Enable by setting `BRIGHTPLATEFORM_SCIM_BEARER_TOKEN` in `.env` (see `./script/show-scim-token.sh`).

```http
Authorization: Bearer SCIM_TOKEN
Accept: application/scim+json
Content-Type: application/scim+json
```

| Method | Path | Description |
|--------|------|-------------|
| GET | `/scim/v2/ServiceProviderConfig` | Capabilities |
| GET/POST | `/scim/v2/Users` | List / create users |
| GET/PUT/PATCH/DELETE | `/scim/v2/Users/{id}` | Manage user |
| GET/POST | `/scim/v2/Groups` | List / create groups |
| GET/PUT/PATCH/DELETE | `/scim/v2/Groups/{id}` | Manage group |

Example:

```bash
curl http://localhost:8080/scim/v2/Users \
  -H "Authorization: Bearer $BRIGHTPLATEFORM_SCIM_BEARER_TOKEN" \
  -H "Accept: application/scim+json"
```

---

## Internal / Ops APIs

Restrict to private network in production. When `BRIGHTPLATEFORM_ADMIN_API_KEY` is set, require:

```http
X-Admin-Api-Key: YOUR_KEY
```

### Set user password

```http
POST /internal/users/{userId}/password
Content-Type: application/json

{"password": "new-secure-password"}
```

### Export audit log (SIEM)

```http
GET /internal/audit/export?tenantId=TENANT_UUID&since=2026-06-18T00:00:00Z&limit=500
X-Admin-Api-Key: YOUR_KEY
```

See [siem-integration.md](./siem-integration.md).

---

## WebAuthn (passkeys)

| Method | Path | Description |
|--------|------|-------------|
| GET | `/webauthn/register/options?userId=` | Registration challenge |
| POST | `/webauthn/register/finish` | Complete registration |
| POST | `/webauthn/authenticate/options` | Auth challenge (`{"email":"…"}`) |
| POST | `/webauthn/authenticate/finish` | Complete authentication |

Used by the `/login` page “Continue with passkey” flow.

---

## Health & observability

| Endpoint | Purpose |
|----------|---------|
| `GET /health` | Simple UP check |
| `GET /actuator/health/liveness` | Kubernetes liveness |
| `GET /actuator/health/readiness` | Kubernetes readiness (DB + Redis) |
| `GET /actuator/prometheus` | Prometheus metrics (production profile) |

---

## Error responses

OAuth2 errors return JSON:

```json
{
  "error": "invalid_client",
  "error_description": "Client authentication failed"
}
```

SCIM errors follow RFC 7644 error schema.

---

## Client registration workflow

1. Sign in to [Developer portal](http://localhost:8080/portal/login)
2. **Applications → Register application**
3. Choose **Public + PKCE** (SPA) or **Confidential** (server / M2M)
4. Copy `client_id` and secret from application detail page
5. Configure your app with issuer URL and scopes

See [integration-brightstatus.md](./integration-brightstatus.md) for a full OIDC client example.

---

## Related documentation

- [docs/README.md](./README.md) — documentation index
- [production-deployment.md](./production-deployment.md) — production HA
- [threat-model.md](./threat-model.md) — security model
- [api-spec.yaml](./api-spec.yaml) — static OpenAPI snapshot
