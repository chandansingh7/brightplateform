# BrightPlateform documentation

Central index for platform documentation.

## Getting started

| Document | Description |
|----------|-------------|
| [for-application-teams.md](./for-application-teams.md) | **Give this to new apps** — what BrightPlateform provides so you do not rebuild IAM/SSO |
| [../README.md](../README.md) | Quick start, modules, configuration |
| [../PLAN.md](../PLAN.md) | Architecture and development phases |
| [integration-brightstatus.md](./integration-brightstatus.md) | Connect BrightStatus as OIDC client |
| [sso-onboarding.md](./sso-onboarding.md) | SSO architecture, app registration, connect checklist (printable) |
| [enterprise-readiness.md](./enterprise-readiness.md) | Enterprise scenario ratings and deployment checklist |

## API reference (Swagger / OpenAPI)

| Resource | URL (local dev) |
|----------|-----------------|
| **Swagger UI** | http://localhost:8080/swagger-ui/index.html |
| **Short link** | http://localhost:8080/docs |
| **OpenAPI JSON** | http://localhost:8080/v3/api-docs |
| **OpenAPI YAML** | http://localhost:8080/v3/api-docs.yaml |
| **Grouped specs** | `/v3/api-docs/oauth`, `/v3/api-docs/scim`, `/v3/api-docs/internal`, `/v3/api-docs/webauthn` |

Human-readable guide: **[api-reference.md](./api-reference.md)**

Static snapshot (optional): **[api-spec.yaml](./api-spec.yaml)**

> **Production:** Swagger UI is disabled when `SPRING_PROFILES_ACTIVE=production`. OpenAPI JSON remains available for tooling — restrict `/v3/api-docs/**` by network policy.

## Operations

| Document | Description |
|----------|-------------|
| [production-deployment.md](./production-deployment.md) | HA, Redis, production checklist |
| [runbooks/README.md](./runbooks/README.md) | Incident response, restarts, Redis failover |
| [siem-integration.md](./siem-integration.md) | Audit log export to SIEM |
| [../deploy/k8s/README.md](../deploy/k8s/README.md) | Kubernetes manifests |

## Security & compliance

| Document | Description |
|----------|-------------|
| [threat-model.md](./threat-model.md) | STRIDE threat model |
| [mtls-gateway.md](./mtls-gateway.md) | mTLS at ingress |
| [compliance/soc2-control-mapping.md](./compliance/soc2-control-mapping.md) | SOC 2 control mapping (template) |
| [compliance/penetration-test-checklist.md](./compliance/penetration-test-checklist.md) | Pen test scope |
| [compliance/sla-template.md](./compliance/sla-template.md) | Customer SLA template |

## Developer portal (HTML UI)

| URL | Purpose |
|-----|---------|
| http://localhost:8080/portal/login | Admin sign-in |
| http://localhost:8080/portal | Dashboard — apps, users, groups, IdPs, audit |

Not covered by Swagger (server-rendered HTML). Use Swagger for REST/OAuth/SCIM APIs only.
