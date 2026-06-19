# SOC 2 control mapping (Type II readiness)

> **Disclaimer:** This document maps BrightPlateform capabilities to common SOC 2 Trust Services Criteria. It is **not** a certification, audit report, or attestation. Engage a licensed CPA firm for formal SOC 2 Type II.

## Scope

BrightGate + BrightIdentity + BrightAuth as the organization’s self-hosted identity platform.

## Trust Services Criteria mapping

| TSC | Control objective | BrightPlateform capability | Evidence / artifact |
|-----|-------------------|---------------------------|---------------------|
| **CC6.1** | Logical access | Portal RBAC (admin/developer/auditor), MFA, account lockout | Portal roles, audit log |
| **CC6.2** | Credential issuance | OAuth2/OIDC, SCIM provisioning, password policies | Client registry, SCIM API |
| **CC6.3** | Role-based access | `portal:access`, scoped permissions, tenant isolation | V11 migration, portal UI |
| **CC6.6** | System boundaries | `/internal/**` network restriction, TLS at ingress | K8s network policy, ingress TLS |
| **CC6.7** | Transmission security | HTTPS, JWT signatures (HS256/RS256) | Ingress config, JWKS endpoint |
| **CC7.2** | Monitoring | Prometheus metrics, audit log, SIEM export | `/actuator/prometheus`, SIEM doc |
| **CC7.3** | Incident evaluation | Audit actions, runbooks | [runbooks/](../runbooks/) |
| **CC8.1** | Change management | Flyway migrations, Git, rolling deploy runbook | Git history, rollout procedure |
| **A1.2** | Availability | K8s replicas, health probes, Redis HA | [production-deployment.md](../production-deployment.md) |

## Gaps to close before audit

| Gap | Remediation |
|-----|-------------|
| No formal change approval workflow | Add PR + review policy in Git |
| No automated vulnerability scanning in CI | Add Dependabot / Snyk |
| No penetration test report | Complete [penetration-test-checklist.md](./penetration-test-checklist.md) with third party |
| No signed SLA with customers | Use [sla-template.md](./sla-template.md) |
| HS256 in dev | Enforce RS256 in production profile |

## Recommended policies (organizational)

1. Access review quarterly (portal admin accounts)
2. Secret rotation every 90 days
3. Audit log retention ≥ 1 year
4. Backup/restore test for PostgreSQL semi-annually

## Evidence collection

For auditors, export:

- Portal audit log via `/internal/audit/export`
- K8s deployment manifests and network policies
- `.env.example` (not production secrets)
- This mapping document + runbooks
