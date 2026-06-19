# mTLS Client Authentication (Gateway / Ingress)

BrightGate supports **OAuth client authentication** at the application layer:

| Method | Where configured | Use case |
|--------|------------------|----------|
| `client_secret_post` / `client_secret_basic` | Developer portal | Server-side apps |
| `private_key_jwt` | Portal → client public key PEM | M2M without shared secrets |
| `none` | Public clients | SPA + PKCE |

**Mutual TLS (mTLS)** — where the TLS client presents an X.509 certificate — is intentionally handled **outside** BrightGate, at the reverse proxy or service mesh. This matches how Okta, Auth0, and Keycloak typically operate: the authorization server validates tokens and client assertions; the network edge validates client certificates.

---

## Why gateway-level mTLS?

1. **Separation of concerns** — TLS termination, cert rotation, and CA trust stores belong at the edge.
2. **Performance** — mTLS handshakes happen once per connection, not per OAuth token request.
3. **Operational fit** — cert provisioning (SPIFFE, cert-manager, corporate PKI) integrates with K8s/Ingress, not JVM keystores.

BrightGate's `/oauth2/token` and `/oauth2/introspect` endpoints remain HTTP behind the gateway. The gateway enforces that only clients with valid certificates can reach token endpoints.

---

## Architecture

```
┌──────────────┐     mTLS      ┌─────────────────┐     HTTP      ┌─────────────┐
│ OAuth client │ ──────────────► │ Ingress / Envoy │ ────────────► │  BrightGate │
│ (client cert)│                 │ validates cert  │               │  :8080      │
└──────────────┘                 └─────────────────┘               └─────────────┘
                                        │
                                 Optional: map cert CN/SAN
                                 → X-Client-Cert-Subject header
```

---

## Nginx example

Terminate mTLS at Nginx and forward to BrightGate:

```nginx
server {
    listen 443 ssl;
    server_name auth.example.com;

    ssl_certificate     /etc/nginx/certs/server.crt;
    ssl_certificate_key /etc/nginx/certs/server.key;
    ssl_client_certificate /etc/nginx/certs/client-ca.crt;
    ssl_verify_client on;

    location /oauth2/token {
        if ($ssl_client_verify != SUCCESS) {
            return 403;
        }
        proxy_pass http://brightgate:8080;
        proxy_set_header X-Forwarded-Proto https;
        proxy_set_header X-Client-Cert-Subject $ssl_client_s_dn;
    }

    location / {
        proxy_pass http://brightgate:8080;
    }
}
```

Restrict mTLS to token/introspect paths only; leave `/oauth2/authorize` and `/login` on standard TLS for browser users.

---

## Envoy / Istio example

```yaml
apiVersion: networking.istio.io/v1beta1
kind: Gateway
metadata:
  name: brightgate-gateway
spec:
  selector:
    istio: ingressgateway
  servers:
    - port:
        number: 443
        name: https
        protocol: HTTPS
      tls:
        mode: MUTUAL
        credentialName: brightgate-server-cert
        caCertificates: /etc/certs/client-ca.crt
      hosts:
        - auth.example.com
---
apiVersion: networking.istio.io/v1beta1
kind: VirtualService
metadata:
  name: brightgate
spec:
  hosts:
    - auth.example.com
  gateways:
    - brightgate-gateway
  http:
    - match:
        - uri:
            prefix: /oauth2/token
      route:
        - destination:
            host: brightgate
            port:
              number: 8080
```

Use a `DestinationRule` with `trafficPolicy.tls.mode: ISTIO_MUTUAL` for mesh-internal mTLS between sidecars.

---

## Kubernetes cert-manager

Issue server and client CA with cert-manager:

```yaml
apiVersion: cert-manager.io/v1
kind: ClusterIssuer
metadata:
  name: brightgate-client-ca
spec:
  ca:
    secretName: brightgate-client-ca-secret
```

Mount the CA into your Ingress controller. Issue per-client certificates from your provisioning pipeline (CI, SPIRE, or internal PKI).

---

## Mapping certificates to OAuth clients

At the gateway you can:

1. **Network-only** — any holder of a cert signed by the client CA may call `/oauth2/token` (pair with `private_key_jwt` or IP allowlists).
2. **Header passthrough** — forward `X-Client-Cert-Subject` or `X-Forwarded-Client-Cert` for future BrightGate policy plugins.
3. **Separate listeners** — public browser traffic on `443`; M2M traffic on `8443` with mandatory mTLS.

BrightGate does not yet validate client cert headers in-process. Use **`private_key_jwt`** for cryptographic client identity at the OAuth layer.

---

## Production checklist

- [ ] Client CA rotated on a defined schedule; CRL or OCSP configured at gateway
- [ ] mTLS required only on `/oauth2/token`, `/oauth2/introspect`, and optionally `/internal/**`
- [ ] Browser-facing routes (`/login`, `/oauth2/authorize`) use standard TLS without client certs
- [ ] `private_key_jwt` configured for M2M clients that bypass shared secrets
- [ ] Internal APIs (`/internal/**`) blocked from public internet (network policy + mTLS or VPN)
- [ ] `BRIGHT_GATE_ISSUER` matches the external HTTPS URL users and clients see

See also [threat-model.md](./threat-model.md) and [enterprise-roadmap.md](./enterprise-roadmap.md).
